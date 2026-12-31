package com.example.board.dto;

import com.example.board.domain.Comment;
import java.time.LocalDateTime;

public record CommentV2Response(Long id, Long postId, Long parentId, boolean parentDeleted,
                                String content, boolean deleted, LocalDateTime createdAt,
                                LocalDateTime updatedAt, int depth, Long authorId,
                                long likeCount, boolean likedByMe, boolean hasChildren) {
    public static CommentV2Response from(Comment c, long count, boolean liked, boolean hasChildren) {
        Comment parent = c.getParent();
        return new CommentV2Response(c.getId(), c.getPost().getId(), parent == null ? null : parent.getId(),
                parent != null && parent.isDeleted(), c.isDeleted() ? null : c.getContent(), c.isDeleted(),
                c.getCreatedAt(), c.getUpdatedAt(), c.getDepth(),
                c.getAuthor() == null ? null : c.getAuthor().getId(),
                c.isDeleted() ? 0 : count, !c.isDeleted() && liked, hasChildren);
    }
}
