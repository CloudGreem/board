package com.example.board.controller;

import com.example.board.dto.*;
import com.example.board.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import org.springframework.security.core.Authentication;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/posts/{postId}/comments")
public class CommentController {
    private final CommentService service;

    @PostMapping
    public ResponseEntity<ApiResponse<CommentResponse>> create(
            @PathVariable Long postId, @Valid @RequestBody CommentCreateRequest request, Authentication auth) {
        var comment = service.create(postId, request.parentId(), request.content(), auth);
        return ResponseEntity.created(URI.create("/api/posts/" + postId + "/comments/" + comment.id()))
                .body(ApiResponse.success(comment));
    }

    @GetMapping
    public ApiResponse<PageResponse<CommentResponse>> list(
            @PathVariable Long postId, @RequestParam(required = false) String page,
            @RequestParam(required = false) String size) {
        return ApiResponse.success(service.list(postId, Paging.parse(page, size)));
    }

    @GetMapping("/{id}")
    public ApiResponse<CommentResponse> get(@PathVariable Long postId, @PathVariable Long id) {
        return ApiResponse.success(service.get(postId, id));
    }

    @PutMapping("/{id}")
    public ApiResponse<CommentResponse> update(@PathVariable Long postId, @PathVariable Long id,
                                               @Valid @RequestBody CommentUpdateRequest request, Authentication auth) {
        return ApiResponse.success(service.update(postId, id, request.content(), auth));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long postId, @PathVariable Long id, Authentication auth) {
        service.delete(postId, id, auth);
        return ResponseEntity.noContent().build();
    }
}
