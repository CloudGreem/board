package com.example.board;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class BoardApplicationTests {

    private static final String POSTS = "/api/posts";
    @Autowired MockMvc mvc;
    @Value("${app.security.username}") String username;
    @Value("${app.security.password}") String password;

    private String basic(String name, String secret) {
        return "Basic " + HttpHeaders.encodeBasicAuth(name, secret, null);
    }

    private ResultMatcher error(String code) {
        return result -> {
            content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON).match(result);
            jsonPath("$.success").value(false).match(result);
            jsonPath("$.code").value(code).match(result);
            jsonPath("$.message").isNotEmpty().match(result);
            jsonPath("$.errors").isMap().match(result);
        };
    }

    @Test
    void missingOrInvalidCredentialsReturnJson() throws Exception {
        for (var request : java.util.List.of(get(POSTS),
                get(POSTS).header("Authorization", basic(username, UUID.randomUUID().toString())))) {
            mvc.perform(request).andExpect(status().isUnauthorized())
                    .andExpect(header().exists("WWW-Authenticate"))
                    .andExpect(error("UNAUTHORIZED"));
        }
    }

    @Test
    void readerCanOnlyRead(@Autowired InMemoryUserDetailsManager users,
                           @Autowired PasswordEncoder encoder) throws Exception {
        String secret = UUID.randomUUID().toString();
        String reader = UUID.randomUUID().toString();
        users.createUser(User.withUsername(reader).password(encoder.encode(secret)).roles("USER").build());
        try {
            String auth = basic(reader, secret);
            mvc.perform(get(POSTS).header("Authorization", auth)).andExpect(status().isOk());
            for (var request : java.util.List.of(post(POSTS), put(POSTS + "/1"), delete(POSTS + "/1"))) {
                mvc.perform(request.header("Authorization", auth))
                        .andExpect(status().isForbidden()).andExpect(error("FORBIDDEN"));
            }
        } finally {
            users.deleteUser(reader);
        }
    }

    @Test
    void adminCrud() throws Exception {
        String auth = basic(username, password);
        String body = """
                {"title":"%s","content":"%s"}
                """.formatted("a".repeat(100), "b".repeat(200));
        String location = mvc.perform(post(POSTS).header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.success").value(true))
                .andExpect(header().exists("Location")).andReturn().getResponse().getHeader("Location");
        mvc.perform(get(POSTS).header("Authorization", auth)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("a".repeat(100)));
        mvc.perform(put(location).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"수정","content":"본문"}
                                """)).andExpect(status().isOk());
        mvc.perform(get(location).header("Authorization", auth)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("수정"))
                .andExpect(jsonPath("$.data.content").value("본문"));
        mvc.perform(delete(location).header("Authorization", auth)).andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mvc.perform(get(location).header("Authorization", auth)).andExpect(status().isNotFound())
                .andExpect(error("POST_NOT_FOUND"));
    }

    @Test
    void rejectsInvalidRequests() throws Exception {
        String auth = basic(username, password);
        for (String[] fields : new String[][]{{" ", "b"}, {"a", " "},
                {"a".repeat(101), "b"}, {"a", "b".repeat(201)}}) {
            String body = """
                    {"title":"%s","content":"%s"}
                    """.formatted(fields[0], fields[1]);
            for (var request : java.util.List.of(post(POSTS), put(POSTS + "/1"))) {
                mvc.perform(request.header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                                .content(body)).andExpect(status().isBadRequest())
                        .andExpect(error("VALIDATION_ERROR"));
            }
        }
        mvc.perform(post(POSTS).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{")).andExpect(status().isBadRequest()).andExpect(error("INVALID_JSON"));
        mvc.perform(get(POSTS + "/abc").header("Authorization", auth))
                .andExpect(status().isBadRequest()).andExpect(error("INVALID_PARAMETER"));
    }

	@Test
	void contextLoads() {
	}

}
