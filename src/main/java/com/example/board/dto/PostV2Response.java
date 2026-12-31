package com.example.board.dto;

import com.example.board.domain.Post;
import java.time.LocalDateTime;

public record PostV2Response(Long id, String title, String content, LocalDateTime createdAt,
                             LocalDateTime updatedAt, Long authorId, long likeCount, boolean likedByMe) {
    public static PostV2Response from(Post post, long count, boolean liked) {
        return new PostV2Response(post.getId(), post.getTitle(), post.getContent(), post.getCreatedAt(),
                post.getUpdatedAt(), post.getAuthor() == null ? null : post.getAuthor().getId(), count, liked);
    }
}
