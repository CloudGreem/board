package com.example.board.controller;

import com.example.board.dto.*;
import com.example.board.exception.ApiException;
import com.example.board.service.CommentV2Service;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2/posts/{postId}/comments")
public class CommentV2Controller {
    private final CommentV2Service service;

    @GetMapping
    public ApiResponse<PageResponse<CommentV2Response>> list(Authentication auth, @PathVariable Long postId,
            @RequestParam(required = false) String parentId,
            @RequestParam(required = false) String page, @RequestParam(required = false) String size) {
        Long parent = null;
        if (parentId != null) {
            try {
                parent = Long.valueOf(parentId);
            } catch (NumberFormatException e) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", "parentId는 숫자여야 합니다.");
            }
        }
        return ApiResponse.success(service.list(auth, postId, parent, Paging.parse(page, size)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CommentV2Response>> create(Authentication auth, @PathVariable Long postId,
            @Valid @RequestBody BoardV2Requests.CommentCreate request) {
        var comment = service.create(auth, postId, request);
        return ResponseEntity.created(URI.create("/api/v2/posts/" + postId + "/comments/" + comment.id()))
                .body(ApiResponse.success(comment));
    }

    @GetMapping("/{commentId}")
    public ApiResponse<CommentV2Response> get(Authentication auth, @PathVariable Long postId,
                                               @PathVariable Long commentId) {
        return ApiResponse.success(service.get(auth, postId, commentId));
    }

    @PutMapping("/{commentId}")
    public ApiResponse<CommentV2Response> update(Authentication auth, @PathVariable Long postId,
            @PathVariable Long commentId, @Valid @RequestBody BoardV2Requests.CommentUpdate request) {
        return ApiResponse.success(service.update(auth, postId, commentId, request));
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> delete(Authentication auth, @PathVariable Long postId, @PathVariable Long commentId) {
        service.delete(auth, postId, commentId);
        return ResponseEntity.noContent().build();
    }
}
