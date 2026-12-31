package com.example.board.controller;

import com.example.board.dto.*;
import com.example.board.service.PostV2Service;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2/posts")
public class PostV2Controller {
    private final PostV2Service service;

    @GetMapping
    public ApiResponse<PageResponse<PostV2Response>> list(Authentication auth,
            @RequestParam(required = false) String page, @RequestParam(required = false) String size) {
        return ApiResponse.success(service.page(auth, Paging.parse(page, size)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PostV2Response>> create(Authentication auth,
            @Valid @RequestBody BoardV2Requests.Post request) {
        var post = service.create(auth, request);
        return ResponseEntity.created(URI.create("/api/v2/posts/" + post.id()))
                .body(ApiResponse.success(post));
    }

    @GetMapping("/{postId}")
    public ApiResponse<PostV2Response> get(Authentication auth, @PathVariable Long postId) {
        return ApiResponse.success(service.get(auth, postId));
    }

    @PutMapping("/{postId}")
    public ApiResponse<PostV2Response> update(Authentication auth, @PathVariable Long postId,
            @Valid @RequestBody BoardV2Requests.Post request) {
        return ApiResponse.success(service.update(auth, postId, request));
    }

    @DeleteMapping("/{postId}")
    public ResponseEntity<Void> delete(Authentication auth, @PathVariable Long postId) {
        service.delete(auth, postId);
        return ResponseEntity.noContent().build();
    }
}
