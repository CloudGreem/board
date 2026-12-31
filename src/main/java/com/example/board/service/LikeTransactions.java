package com.example.board.service;

import com.example.board.domain.*;
import com.example.board.repository.*;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LikeTransactions {
    private final MemberService members;
    private final BoardTargets targets;
    private final PostLikeRepository posts;
    private final CommentLikeRepository comments;
    private final EntityManager em;

    @Transactional
    public void post(Authentication auth, Long postId, boolean set) {
        Member actor = members.writeActor(auth);
        Post post = targets.post(postId, true);
        LikeKey key = new LikeKey(actor.getId(), post.getId());
        var current = posts.lockByKey(key);
        if (set && current.isEmpty()) {
            insert(new PostLike(actor, post), "post_likes");
        } else if (!set) {
            current.ifPresent(posts::delete);
        }
    }

    @Transactional
    public void comment(Authentication auth, Long postId, Long commentId, boolean set) {
        Member actor = members.writeActor(auth);
        targets.post(postId, true);
        Comment comment = targets.activeComment(postId, commentId, true);
        LikeKey key = new LikeKey(actor.getId(), comment.getId());
        var current = comments.lockByKey(key);
        if (set && current.isEmpty()) {
            insert(new CommentLike(actor, comment), "comment_likes");
        } else if (!set) {
            current.ifPresent(comments::delete);
        }
    }

    private void insert(Object entity, String table) {
        try {
            em.persist(entity);
            em.flush();
        } catch (RuntimeException failure) {
            // Only a recognized target-table primary-key duplicate is eligible for retry.
            // Do not convert arbitrary constraint violations or failed transactions into success.
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
                    String name = violation.getConstraintName();
                    if (name != null && violation.getSQLException().getErrorCode() == 1062) {
                        String key = name.replace("`", "").replace("'", "").replace("\"", "")
                                .toLowerCase(java.util.Locale.ROOT);
                        if (key.equals("primary") || key.equals(table + ".primary")) {
                            throw new DuplicateLike(failure);
                        }
                    }
                }
            }
            throw failure;
        }
    }

    static final class DuplicateLike extends RuntimeException {
        DuplicateLike(Throwable cause) { super(cause); }
    }
}
