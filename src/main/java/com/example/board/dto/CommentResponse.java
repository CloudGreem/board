package com.example.board.dto;

import com.example.board.domain.Comment;
import java.time.LocalDateTime;
import java.util.List;

public record CommentResponse(Long id, Long postId, Long parentId, boolean parentDeleted,
                              String content, boolean deleted, LocalDateTime createdAt,
                              LocalDateTime updatedAt, List<CommentResponse> replies) {
    public static CommentResponse from(Comment c) {
        return from(c, List.of());
    }

    public static CommentResponse from(Comment c, List<CommentResponse> replies) {
        Comment parent = c.getParent();
        return new CommentResponse(c.getId(), c.getPost().getId(),
                parent == null ? null : parent.getId(), parent != null && parent.isDeleted(),
                c.isDeleted() ? null : c.getContent(), c.isDeleted(),
                c.getCreatedAt(), c.getUpdatedAt(), replies);
    }
}
