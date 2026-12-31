package com.example.board;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import static org.junit.jupiter.api.Assertions.*;
import com.example.board.domain.Comment;
import com.example.board.domain.Post;
import com.example.board.repository.CommentRepository;
import com.example.board.repository.PostRepository;
import jakarta.persistence.EntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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

@SpringBootTest(properties = "spring.jpa.properties.hibernate.session_factory.statement_inspector=com.example.board.BoardApplicationTests$SqlCapture")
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
        String path = POSTS + "/1/comments";
        for (String auth : List.of("", basic(username, UUID.randomUUID().toString()))) {
            for (var request : List.of(get(POSTS + "/page"), get(path), post(path),
                    get(path + "/1"), put(path + "/1"), delete(path + "/1"))) {
                if (!auth.isEmpty()) request.header("Authorization", auth);
                mvc.perform(request).andExpect(status().isUnauthorized())
                        .andExpect(header().exists("WWW-Authenticate")).andExpect(error("UNAUTHORIZED"));
            }
        }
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
            String path = thread(article());
            String url = add(path, null);
            for (String read : List.of(POSTS + "/page", path, url)) {
                mvc.perform(get(read).header("Authorization", auth)).andExpect(status().isOk());
            }
            for (var write : List.of(post(path), put(url), delete(url))) {
                mvc.perform(write.header("Authorization", auth)).andExpect(status().isForbidden())
                        .andExpect(error("FORBIDDEN"));
            }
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

    @Autowired PostRepository posts;
    @Autowired CommentRepository comments;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;

    private String admin() {
        return basic(username, password);
    }

    private Post article() {
        return posts.save(new Post("title", "body"));
    }

    private String thread(Post p) {
        return POSTS + "/" + p.getId() + "/comments";
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.header("Authorization", admin())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String add(String path, Long parent) throws Exception {
        var result = send(post(path), "{\"content\":\"x\",\"parentId\":" + parent + "}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.success").value(true))
                .andReturn().getResponse();
        String url = result.getHeader("Location");
        assertEquals(path + "/" + new tools.jackson.databind.ObjectMapper()
                .readTree(result.getContentAsString()).get("data").get("id").asLong(), url);
        return url;
    }

    private Long key(String path) {
        return Long.valueOf(path.substring(path.lastIndexOf('/') + 1));
    }

    @Test
    void threadsAndTombstones() throws Exception {
        String a = thread(article()), b = thread(article());
        String root = add(a, null), reply = add(a, key(root));
        String other = add(b, null);
        add(b, key(other));
        String body = "{\"content\":\"secret\",\"postId\":-1,\"parentId\":-1}";
        for (String url : List.of(root, reply)) {
            send(put(url), body).andExpect(status().isOk());
            send(get(url), "").andExpect(jsonPath("$.data.content").value("secret"));
        }
        send(get(b + "/" + key(root)), "").andExpect(status().isNotFound());
        for (String invalid : List.of(reply, other)) {
            send(post(a), "{\"content\":\"x\",\"parentId\":" + key(invalid) + "}")
                    .andExpect(status().isBadRequest()).andExpect(error("INVALID_PARENT"));
        }
        send(post(POSTS + "/-1/comments"), body).andExpect(error("POST_NOT_FOUND"));
        send(post(a), body).andExpect(error("COMMENT_NOT_FOUND"));
        assertEquals(4, comments.count());
        send(delete(root), "").andExpect(status().isNoContent()).andExpect(content().string(""));
        for (var request : List.of(get(root), delete(root), put(root),
                post(a))) {
            send(request, "{\"content\":\"x\",\"parentId\":" + key(root) + "}")
                    .andExpect(status().isNotFound()).andExpect(error("COMMENT_NOT_FOUND"));
        }
        send(get(reply), "").andExpect(jsonPath("$.data.parentDeleted").value(true));
        send(get(a), "").andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].deleted").value(true))
                .andExpect(jsonPath("$.data.items[0].content").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.items[0].replies[0].id").value(key(reply)));
        send(delete(reply), "").andExpect(status().isNoContent());
        send(get(a), "").andExpect(jsonPath("$.data.totalElements").value(0));
        assertEquals(4, comments.count());
        send(delete(a.replace("/comments", "")), "").andExpect(status().isNoContent());
        em.flush();
        em.clear();
        assertEquals(2, comments.count());
        send(get(b), "").andExpect(jsonPath("$.data.items[0].replies.length()").value(1));
    }

    @Test
    void commentBoundaries() throws Exception {
        String path = thread(article());
        String root = add(path, null);
        String reply = add(path, key(root));
        for (String url : List.of(root, reply)) {
            String parent = url.equals(root) ? "null" : key(root).toString();
            String suffix = "\"parentId\":" + parent + "}";
            String max = "{\"content\":\"" + "x".repeat(500) + "\"," + suffix;
            send(post(path), max).andExpect(status().isCreated());
            send(put(url), "{\"content\":\"y\"}").andExpect(status().isOk());
            send(put(url), max).andExpect(status().isOk());
            long count = comments.count();
            for (String value : List.of("", "\"content\":null,", "\"content\":\"\",",
                    "\"content\":\"  \",", "\"content\":\"" + "x".repeat(501) + "\",")) {
                for (var request : List.of(post(path), put(url))) {
                    send(request, "{" + value + suffix).andExpect(status().isBadRequest())
                            .andExpect(error("VALIDATION_ERROR")).andExpect(jsonPath("$.errors.content").exists());
                }
            }
            assertEquals(count, comments.count());
            send(get(url), "").andExpect(jsonPath("$.data.content").value("x".repeat(500)));
        }
    }

    public static class SqlCapture implements org.hibernate.resource.jdbc.spi.StatementInspector {
        static final List<String> queries = new ArrayList<>();

        public String inspect(String sql) {
            queries.add(sql);
            return sql;
        }
    }

    @Test
    void databasePages() throws Exception {
        String page = POSTS + "/page";
        send(get(page), "").andExpect(jsonPath("$.data.items").isEmpty());
        Post p = article();
        String path = thread(p);
        send(get(path), "").andExpect(jsonPath("$.data.items").isEmpty());
        List<Long> articles = new ArrayList<>(List.of(p.getId()));
        List<Long> roots = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            if (i > 0) articles.add(0, article().getId());
            Comment root = comments.save(new Comment(p, null, "a"));
            roots.add(root.getId());
            comments.save(new Comment(p, root, "b"));
        }
        em.flush();
        jdbc.update("update posts set created_at = current_timestamp");
        jdbc.update("update comments set created_at = current_timestamp");
        em.clear();
        var all = send(get(POSTS), "").andExpect(jsonPath("$.data.length()").value(21));
        for (int i = 0; i < 21; i++) all.andExpect(jsonPath("$.data[" + i + "].id").value(articles.get(i)));
        for (String url : List.of(page, path)) {
            for (String query : List.of("page=-1", "size=0", "size=101", "page=x", "size=x")) {
                send(get(url + "?" + query), "").andExpect(status().isBadRequest())
                        .andExpect(error("INVALID_PARAMETER"));
            }
            for (int size : List.of(1, 100)) {
                send(get(url + "?size=" + size), "").andExpect(jsonPath("$.data.page").value(0))
                        .andExpect(jsonPath("$.data.items.length()").value(Math.min(size, 21)));
            }
            for (int n = 0; n <= 3; n++) {
                em.clear();
                SqlCapture.queries.clear();
                int length = Math.max(0, Math.min(10, 21 - 10 * n));
                var response = send(get(url + (n == 0 ? "" : "?page=" + n)), "")
                        .andExpect(status().isOk()).andExpect(jsonPath("$.data.page").value(n))
                        .andExpect(jsonPath("$.data.size").value(10))
                        .andExpect(jsonPath("$.data.totalElements").value(21))
                        .andExpect(jsonPath("$.data.totalPages").value(3))
                        .andExpect(jsonPath("$.data.hasNext").value(n < 2))
                        .andExpect(jsonPath("$.data.hasPrevious").value(n > 0))
                        .andExpect(jsonPath("$.data.items.length()").value(length));
                assertTrue(SqlCapture.queries.size() <= 4);
                assertTrue(SqlCapture.queries.stream().anyMatch(s -> s.contains("fetch first") || s.contains("limit")));
                for (int j = 0; j < length; j++) {
                    response.andExpect(jsonPath("$.data.items[" + j + "].id")
                            .value((url.equals(page) ? articles : roots).get(n * 10 + j)));
                }
            }
        }
    }

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void cascadeRollback(@Autowired org.springframework.transaction.PlatformTransactionManager manager,
                         @Autowired com.example.board.service.PostService service) {
        var tx = new org.springframework.transaction.support.TransactionTemplate(manager);
        Post post = article();
        try {
            Comment root = comments.save(new Comment(post, null, "root"));
            comments.save(new Comment(post, root, "reply"));
            root.delete();
            comments.save(root);
            var before = jdbc.queryForList("select * from comments order by id");
            assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(status -> {
                service.delete(post.getId());
                em.flush();
                assertEquals(0, comments.count());
                assertFalse(posts.existsById(post.getId()));
                throw new IllegalStateException("forced rollback");
            }));
            assertEquals(before, jdbc.queryForList("select * from comments order by id"));
            assertEquals(post.getTitle(), posts.findById(post.getId()).orElseThrow().getTitle());
        } finally {
            service.delete(post.getId());
        }
    }

	@Test
	void contextLoads() {
	}

}
