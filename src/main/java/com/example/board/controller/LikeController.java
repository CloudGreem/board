package com.example.board.controller;

import com.example.board.exception.ApiException;
import com.example.board.service.LikeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2/posts/{postId}")
public class LikeController {
    private final LikeService service;

    private void requireEmpty(byte[] body) {
        if (body != null && body.length != 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "좋아요 요청은 본문을 허용하지 않습니다.");
        }
    }

    @PutMapping("/likes/me")
    public ResponseEntity<Void> likePost(Authentication auth, @PathVariable Long postId,
            @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        service.post(auth, postId, true);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/likes/me")
    public ResponseEntity<Void> unlikePost(Authentication auth, @PathVariable Long postId,
            @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        service.post(auth, postId, false);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/comments/{commentId}/likes/me")
    public ResponseEntity<Void> likeComment(Authentication auth, @PathVariable Long postId,
            @PathVariable Long commentId, @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        service.comment(auth, postId, commentId, true);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/comments/{commentId}/likes/me")
    public ResponseEntity<Void> unlikeComment(Authentication auth, @PathVariable Long postId,
            @PathVariable Long commentId, @RequestBody(required = false) byte[] body) {
        requireEmpty(body);
        service.comment(auth, postId, commentId, false);
        return ResponseEntity.noContent().build();
    }
}
