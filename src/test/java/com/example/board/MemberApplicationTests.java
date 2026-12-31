package com.example.board;

import com.example.board.domain.Member;
import com.example.board.repository.MemberRepository;
import com.example.board.service.MemberService;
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
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.example.board.BoardApplicationTests$SqlCapture")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class MemberApplicationTests {
    private static final String MEMBERS = "/api/v2/members";
    private static final String ADMIN = "/api/v2/admin/members";
    private static final String SECRET = "MemberTest-pass-01";
    @Autowired MockMvc mvc;
    @Autowired MemberRepository repository;
    @Autowired PasswordEncoder encoder;
    @Autowired InMemoryUserDetailsManager memory;
    @Autowired MemberService service;
    @Value("${app.security.username}") String adminName;
    @Value("${app.security.password}") String adminPassword;

    private static String name() { return "m_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20); }
    private static String basic(String user, String password) {
        return "Basic " + HttpHeaders.encodeBasicAuth(user, password, null);
    }
    private String admin() { return basic(adminName, adminPassword); }
    private static String request(String user, String password) {
        return """
                {"username":"%s","displayName":"Test user","password":"%s"}
                """.formatted(user, password);
    }
    private String register(String user) throws Exception {
        return mvc.perform(post(MEMBERS).contentType(MediaType.APPLICATION_JSON).content(request(user, SECRET)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value(user.toLowerCase(Locale.ROOT)))
                .andExpect(jsonPath("$.data.role").value("USER"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andExpect(header().exists("Location")).andReturn().getResponse().getHeader("Location");
    }

    @Test
    void registrationAndLegacyAuthorization() throws Exception {
        String user = name();
        String location = register(user.toUpperCase(Locale.ROOT));
        Member member = repository.findByUsernameKey(user).orElseThrow();
        assertNotEquals(SECRET, member.getPasswordHash());
        assertTrue(encoder.matches(SECRET, member.getPasswordHash()));
        String auth = basic(user, SECRET);
        mvc.perform(get(location).header("Authorization", auth)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(member.getId()));
        mvc.perform(get(MEMBERS + "/me").header("Authorization", auth)).andExpect(status().isOk());
        mvc.perform(get("/api/posts").header("Authorization", auth)).andExpect(status().isOk());
        mvc.perform(post("/api/posts").header("Authorization", auth)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get(ADMIN).header("Authorization", auth)).andExpect(status().isForbidden());
        mvc.perform(get(MEMBERS + "/me")).andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"));
        mvc.perform(get("/api/v2/not-implemented").header("Authorization", auth)).andExpect(status().isForbidden());
    }

    @Test
    void registrationRejectsDuplicateAndUntrustedFields() throws Exception {
        String user = name();
        register(user);
        mvc.perform(post(MEMBERS).contentType(MediaType.APPLICATION_JSON)
                        .content(request(user.toUpperCase(Locale.ROOT), SECRET)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("USERNAME_ALREADY_EXISTS"));
        mvc.perform(post(MEMBERS).contentType(MediaType.APPLICATION_JSON)
                        .content(request(name(), SECRET).replace("}", ",\"role\":\"ADMIN\"}")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(post(MEMBERS).contentType(MediaType.APPLICATION_JSON).content(request(name(), "short")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(MEMBERS).contentType(MediaType.APPLICATION_JSON).content(request(name(), "가".repeat(25))))
                .andExpect(status().isBadRequest());
        mvc.perform(post(MEMBERS).contentType(MediaType.APPLICATION_JSON).content(request("bad name", SECRET)))
                .andExpect(status().isBadRequest());
        String reserved = name();
        memory.createUser(User.withUsername(reserved).password(encoder.encode(SECRET)).roles("USER").build());
        try {
            mvc.perform(post(MEMBERS).contentType(MediaType.APPLICATION_JSON).content(request(reserved, SECRET)))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("USERNAME_ALREADY_EXISTS"));
        } finally {
            memory.deleteUser(reserved);
        }
        assertNotNull(repository.findByLegacyAdminKey((byte) 1).orElseThrow());
    }

    @Test
    void selfProfilePasswordAndDisable() throws Exception {
        String user = name();
        String location = register(user);
        String other = register(name());
        String auth = basic(user, SECRET);
        mvc.perform(get(other).header("Authorization", auth)).andExpect(status().isForbidden());
        mvc.perform(put(MEMBERS + "/me").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"displayName\":\"Updated\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.displayName").value("Updated"));
        String newSecret = "NewMember-pass-02";
        String change = """
                {"currentPassword":"%s","newPassword":"%s"}
                """.formatted(SECRET, newSecret);
        mvc.perform(put(MEMBERS + "/me/password").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(change.replace(SECRET, "wrong-password")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));
        mvc.perform(put(MEMBERS + "/me/password").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(change))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        mvc.perform(get(location).header("Authorization", auth)).andExpect(status().isUnauthorized());
        String newAuth = basic(user, newSecret);
        mvc.perform(delete(MEMBERS + "/me").header("Authorization", newAuth))
                .andExpect(status().isNoContent());
        mvc.perform(get(location).header("Authorization", newAuth)).andExpect(status().isUnauthorized());
        assertEquals(Member.Status.INACTIVE, repository.findByUsernameKey(user).orElseThrow().getStatus());
        mvc.perform(get(location).header("Authorization", admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));
    }

    @Test
    void adminManagementAndLegacyIdentity() throws Exception {
        String user = name();
        String location = register(user);
        Long id = repository.findByUsernameKey(user).orElseThrow().getId();
        Member admin = repository.findByLegacyAdminKey((byte) 1).orElseThrow();
        assertNull(admin.getPasswordHash());
        service.initializeAdmin(adminName);
        assertEquals(admin.getId(), repository.findByLegacyAdminKey((byte) 1).orElseThrow().getId());
        mvc.perform(get(MEMBERS + "/me").header("Authorization", admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ADMIN"));
        mvc.perform(get(ADMIN + "?page=0&size=1").header("Authorization", admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.size").value(1));
        mvc.perform(get(ADMIN + "?size=101").header("Authorization", admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(delete(ADMIN + "/" + admin.getId()).header("Authorization", admin()))
                .andExpect(status().isForbidden());
        for (int i = 0; i < 2; i++) {
            mvc.perform(delete(ADMIN + "/" + id).header("Authorization", admin())).andExpect(status().isNoContent());
        }
        mvc.perform(get(location).header("Authorization", basic(user, SECRET))).andExpect(status().isUnauthorized());

        String reader = name();
        memory.createUser(User.withUsername(reader).password(encoder.encode(SECRET)).roles("USER").build());
        try {
            mvc.perform(get("/api/posts").header("Authorization", basic(reader, SECRET))).andExpect(status().isOk());
            mvc.perform(get(MEMBERS + "/me").header("Authorization", basic(reader, SECRET)))
                    .andExpect(status().isForbidden());
        } finally {
            memory.deleteUser(reader);
        }
    }
}
