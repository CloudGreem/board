package com.example.board;

import com.example.board.domain.LikeKey;
import com.example.board.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:board-v2-test;MODE=MySQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class BoardV2ApplicationTests {
    private static final String POSTS = "/api/v2/posts";
    private static final String SECRET = "MemberTest-pass-01";
    @Autowired MockMvc mvc;
    @Autowired MemberRepository members;
    @Autowired PostRepository posts;
    @Autowired CommentRepository comments;
    @Autowired PostLikeRepository postLikes;
    @Autowired CommentLikeRepository commentLikes;
    @Value("${app.security.username}") String adminName;
    @Value("${app.security.password}") String adminPassword;

    record Actor(Long id, String authorization) {}

    private String basic(String user, String pass) {
        return "Basic " + HttpHeaders.encodeBasicAuth(user, pass, null);
    }

    private Actor user() throws Exception {
        String username = "u_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        mvc.perform(post("/api/v2/members").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"displayName\":\"V2 tester\",\"password\":\"" + SECRET + "\"}"))
                .andExpect(status().isCreated());
        return new Actor(members.findByUsernameKey(username).orElseThrow().getId(), basic(username, SECRET));
    }

    private String admin() { return basic(adminName, adminPassword); }

    private long id(String url) { return Long.parseLong(url.substring(url.lastIndexOf('/') + 1)); }

    private String postFor(Actor actor) throws Exception {
        return mvc.perform(post(POSTS).header("Authorization", actor.authorization()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"V2 test\",\"content\":\"temporary\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.authorId").value(actor.id()))
                .andReturn().getResponse().getHeader("Location");
    }

    private String commentFor(Actor actor, String post, Long parent, int depth) throws Exception {
        String body = "{\"content\":\"depth " + depth + "\"" + (parent == null ? "" : ",\"parentId\":" + parent) + "}";
        return mvc.perform(post(post + "/comments").header("Authorization", actor.authorization())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.depth").value(depth))
                .andExpect(jsonPath("$.data.authorId").value(actor.id()))
                .andReturn().getResponse().getHeader("Location");
    }

    private ResultActions getAs(String url, String auth) throws Exception {
        return mvc.perform(get(url).header("Authorization", auth));
    }

    private void removePost(String post) throws Exception {
        mvc.perform(delete(post).header("Authorization", admin())).andExpect(status().isNoContent());
    }

    @Test
    void nestedDepthAndV1Compatibility() throws Exception {
        Actor a = user();
        String post = postFor(a);
        try {
            List<String> chain = new ArrayList<>();
            Long parent = null;
            for (int i = 0; i <= 5; i++) {
                String child = commentFor(a, post, parent, i);
                chain.add(child);
                parent = id(child);
            }
            String last = chain.get(5);
            mvc.perform(post(post + "/comments").header("Authorization", a.authorization())
                            .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"too deep\",\"parentId\":" + id(last) + "}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("COMMENT_DEPTH_EXCEEDED"));
            String v1 = post.replace("/api/v2/posts", "/api/posts");
            mvc.perform(post(v1 + "/comments").header("Authorization", admin())
                            .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"legacy\",\"parentId\":" + id(chain.get(1)) + "}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_PARENT"));
            getAs(v1 + "/comments/" + id(chain.get(2)), admin()).andExpect(status().isNotFound());
            getAs(v1 + "/comments", admin()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items[0].replies[0].id").value(id(chain.get(1))))
                    .andExpect(jsonPath("$.data.items[0].replies[0].replies").isEmpty())
                    .andExpect(jsonPath("$.data.items[0].depth").doesNotExist());

            for (int i = 0; i < 5; i++) {
                mvc.perform(delete(chain.get(i)).header("Authorization", a.authorization())).andExpect(status().isNoContent());
            }
            getAs(post + "/comments", a.authorization()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalElements").value(1))
                    .andExpect(jsonPath("$.data.items[0].deleted").value(true))
                    .andExpect(jsonPath("$.data.items[0].content").value(org.hamcrest.Matchers.nullValue()))
                    .andExpect(jsonPath("$.data.items[0].hasChildren").value(true));
            for (int i = 0; i < 5; i++) {
                getAs(post + "/comments?parentId=" + id(chain.get(i)), a.authorization())
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.data.items[0].id").value(id(chain.get(i + 1))))
                        .andExpect(jsonPath("$.data.items[0].parentDeleted").value(true));
            }
            getAs(chain.get(1), a.authorization()).andExpect(status().isNotFound());
            getAs(v1 + "/comments", admin()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalElements").value(0));
            mvc.perform(delete(last).header("Authorization", a.authorization())).andExpect(status().isNoContent());
            getAs(post + "/comments", a.authorization()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalElements").value(0));
            getAs(post + "/comments?parentId=" + id(chain.get(0)), a.authorization()).andExpect(status().isNotFound());
        } finally {
            removePost(post);
        }
    }

    @Test
    void ownerAuthorizationAndInputRules() throws Exception {
        Actor a = user(), b = user();
        String post = postFor(a);
        String other = postFor(b);
        try {
            String root = commentFor(a, post, null, 0);
            String changed = "{\"title\":\"edited\",\"content\":\"edited\"}";
            mvc.perform(put(post).header("Authorization", b.authorization()).contentType(MediaType.APPLICATION_JSON).content(changed))
                    .andExpect(status().isForbidden());
            mvc.perform(delete(post).header("Authorization", b.authorization())).andExpect(status().isForbidden());
            mvc.perform(put(root).header("Authorization", b.authorization()).contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"no\"}"))
                    .andExpect(status().isForbidden());
            mvc.perform(delete(root).header("Authorization", b.authorization())).andExpect(status().isForbidden());
            mvc.perform(put(post).header("Authorization", a.authorization()).contentType(MediaType.APPLICATION_JSON).content(changed))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("edited"));
            mvc.perform(put(root).header("Authorization", a.authorization()).contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"yes\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").value("yes"));
            mvc.perform(put(root).header("Authorization", a.authorization()).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"content\":\"wrong\",\"parentId\":1}")).andExpect(status().isBadRequest());
            mvc.perform(post(other + "/comments").header("Authorization", b.authorization()).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"content\":\"wrong\",\"parentId\":" + id(root) + "}"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_PARENT"));
            getAs(other + "/comments/" + id(root), b.authorization()).andExpect(status().isNotFound());
            mvc.perform(post(post + "/comments").header("Authorization", a.authorization()).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"content\":\"" + "x".repeat(501) + "\"}")).andExpect(status().isBadRequest());
            mvc.perform(get(post)).andExpect(status().isUnauthorized());
            mvc.perform(put(post + "/likes/me")).andExpect(status().isUnauthorized());
            mvc.perform(post(post.replace("/api/v2/posts", "/api/posts") + "/comments")
                    .header("Authorization", a.authorization())).andExpect(status().isForbidden());
        } finally {
            removePost(post);
            removePost(other);
        }
    }

    @Test
    void bothLikesIdempotentAndCascadeWithLegacyDelete() throws Exception {
        Actor a = user(), b = user();
        String post = postFor(a);
        long postId = id(post);
        String root = commentFor(a, post, null, 0);
        String reply = commentFor(b, post, id(root), 1);
        long rootId = id(root), replyId = id(reply);
        try {
            var updated = posts.findById(postId).orElseThrow().getUpdatedAt();
            var commentUpdated = comments.findById(rootId).orElseThrow().getUpdatedAt();
            for (String url : List.of(post, root, reply)) {
                for (int i = 0; i < 2; i++) {
                    mvc.perform(put(url + "/likes/me").header("Authorization", a.authorization()))
                            .andExpect(status().isNoContent()).andExpect(content().string(""));
                }
                mvc.perform(put(url + "/likes/me").header("Authorization", b.authorization())).andExpect(status().isNoContent());
                getAs(url, a.authorization()).andExpect(status().isOk())
                        .andExpect(jsonPath("$.data.likeCount").value(2))
                        .andExpect(jsonPath("$.data.likedByMe").value(true));
                for (int i = 0; i < 2; i++) {
                    mvc.perform(delete(url + "/likes/me").header("Authorization", a.authorization())).andExpect(status().isNoContent());
                }
                getAs(url, a.authorization()).andExpect(status().isOk())
                        .andExpect(jsonPath("$.data.likeCount").value(1))
                        .andExpect(jsonPath("$.data.likedByMe").value(false));
                getAs(url, b.authorization()).andExpect(jsonPath("$.data.likedByMe").value(true));
            }
            assertEquals(updated, posts.findById(postId).orElseThrow().getUpdatedAt());
            assertEquals(commentUpdated, comments.findById(rootId).orElseThrow().getUpdatedAt());
            mvc.perform(delete(root.replace("/api/v2/posts", "/api/posts")).header("Authorization", admin()))
                    .andExpect(status().isNoContent());
            assertFalse(commentLikes.existsById(new LikeKey(b.id(), rootId)));
            assertTrue(commentLikes.existsById(new LikeKey(b.id(), replyId)));
            mvc.perform(put(root + "/likes/me").header("Authorization", a.authorization())).andExpect(status().isNotFound());
            getAs(post + "/comments", a.authorization()).andExpect(jsonPath("$.data.items[0].likeCount").value(0))
                    .andExpect(jsonPath("$.data.items[0].hasChildren").value(true));
        } finally {
            mvc.perform(delete(post.replace("/api/v2/posts", "/api/posts")).header("Authorization", admin()))
                    .andExpect(status().isNoContent());
        }
        assertFalse(posts.existsById(postId));
        assertFalse(comments.existsById(rootId));
        assertFalse(comments.existsById(replyId));
        assertFalse(postLikes.existsById(new LikeKey(b.id(), postId)));
        assertFalse(commentLikes.existsById(new LikeKey(b.id(), replyId)));
    }

    @Test
    void siblingPagingAndStrictInputs() throws Exception {
        Actor a = user();
        String post = postFor(a);
        try {
            String root = commentFor(a, post, null, 0);
            String second = commentFor(a, post, null, 0);
            String firstReply = commentFor(a, post, id(root), 1);
            String secondReply = commentFor(a, post, id(root), 1);
            getAs(post + "/comments?page=0&size=1", a.authorization()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalElements").value(2))
                    .andExpect(jsonPath("$.data.items[0].id").value(id(root)));
            getAs(post + "/comments?page=1&size=1", a.authorization()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items[0].id").value(id(second)));
            getAs(post + "/comments?parentId=" + id(root) + "&size=1", a.authorization()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalElements").value(2))
                    .andExpect(jsonPath("$.data.items[0].id").value(id(firstReply)));
            getAs(post + "/comments?parentId=" + id(root) + "&size=1&page=1", a.authorization()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items[0].id").value(id(secondReply)));
            getAs(post + "/comments?parentId=" + id(root) + "&page=8", a.authorization()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items").isEmpty());
            getAs(post + "/comments?parentId=", a.authorization()).andExpect(status().isBadRequest());
            getAs(post + "/comments?size=101", a.authorization()).andExpect(status().isBadRequest());
            getAs(POSTS + "?page=-1", a.authorization()).andExpect(status().isBadRequest());
            getAs(POSTS, a.authorization()).andExpect(status().isOk()).andExpect(jsonPath("$.data.size").value(10));
        } finally {
            removePost(post);
        }
    }

    @Test
    void concurrentDuplicateLikesH2() throws Exception {
        Actor a = user();
        String post = postFor(a);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2), start = new CountDownLatch(1);
        try {
            Callable<Integer> call = () -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("barrier timeout");
                return mvc.perform(put(post + "/likes/me").header("Authorization", a.authorization()))
                        .andReturn().getResponse().getStatus();
            };
            var one = pool.submit(call);
            var two = pool.submit(call);
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            assertEquals(204, one.get(20, TimeUnit.SECONDS).intValue());
            assertEquals(204, two.get(20, TimeUnit.SECONDS).intValue());
            getAs(post, a.authorization()).andExpect(jsonPath("$.data.likeCount").value(1));
            assertTrue(postLikes.existsById(new LikeKey(a.id(), id(post))));
        } finally {
            start.countDown();
            pool.shutdownNow();
            pool.awaitTermination(10, TimeUnit.SECONDS);
            removePost(post);
        }
    }
}
