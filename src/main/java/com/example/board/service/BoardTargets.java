package com.example.board.service;

import com.example.board.domain.*;
import com.example.board.exception.ApiException;
import com.example.board.exception.PostNotFoundException;
import com.example.board.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import java.util.Objects;

/** Must be invoked within a service transaction. All writes lock the post before its comments. */
@Component
@RequiredArgsConstructor
public class BoardTargets {
    private final PostRepository posts;
    private final CommentRepository comments;
    private final CommentLikeRepository commentLikes;

    public Post post(Long id, boolean lock) {
        return (lock ? posts.lockById(id) : posts.findById(id))
                .orElseThrow(() -> new PostNotFoundException(id));
    }

    public Comment activeComment(Long postId, Long id, boolean lock) {
        return (lock ? comments.lockActiveInPost(postId, id) : comments.findById(id))
                .filter(c -> !c.isDeleted() && postId.equals(c.getPost().getId()))
                .orElseThrow(BoardTargets::missingComment);
    }

    public Comment parent(Long postId, Long id, int maxDepth) {
        if (id == null) return null;
        Comment parent = comments.lockActiveInPost(postId, id).orElse(null);
        if (parent == null) {
            // Do not lock a comment belonging to another post. The current-read lookup above
            // is authoritative for this post; the fallback only classifies foreign parents.
            boolean foreign = comments.findById(id)
                    .filter(c -> !c.isDeleted() && !postId.equals(c.getPost().getId())).isPresent();
            if (foreign) throw invalidParent();
            throw missingComment();
        }
        if (parent.getDepth() >= maxDepth) {
            if (maxDepth == 1) throw invalidParent();
            throw new ApiException(HttpStatus.BAD_REQUEST, "COMMENT_DEPTH_EXCEEDED", "대댓글은 최대 깊이 5까지 가능합니다.");
        }
        return parent;
    }

    public void requireOwner(Member actor, Member author) {
        if (actor.getRole() != Member.Role.ADMIN && (author == null || !Objects.equals(actor.getId(), author.getId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "접근 권한이 없습니다.");
        }
    }

    public void deleteComment(Comment comment) {
        commentLikes.removeAllForComment(comment.getId());
        comment.delete();
    }

    public static ApiException missingComment() {
        return new ApiException(HttpStatus.NOT_FOUND, "COMMENT_NOT_FOUND", "댓글을 찾을 수 없습니다.");
    }

    private static ApiException invalidParent() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARENT", "같은 게시글의 허용된 댓글만 부모로 지정할 수 있습니다.");
    }
}
