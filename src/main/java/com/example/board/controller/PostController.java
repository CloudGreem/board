package com.example.board.controller;

import com.example.board.dto.ApiResponse;
import com.example.board.dto.PageResponse;
import com.example.board.dto.PostCreateRequest;
import com.example.board.dto.PostUpdateRequest;
import com.example.board.dto.PostResponse;
import com.example.board.service.PostService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import org.springframework.security.core.Authentication;
import java.util.List;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @GetMapping("/page")
    public ApiResponse<PageResponse<PostResponse>> page(@RequestParam(required = false) String page,
                                                        @RequestParam(required = false) String size) {
        return ApiResponse.success(postService.page(Paging.parse(page, size)));
    }

    // 게시글 생성
    @PostMapping
    public ResponseEntity<ApiResponse<PostResponse>> create(
            @Valid @RequestBody PostCreateRequest request, Authentication auth
    ) {

        PostResponse response = postService.create(request, auth);

        return ResponseEntity
                .created(URI.create("/api/posts/" + response.getId()))
                .body(ApiResponse.success(response));
    }

    // 전체 게시글 조회
    @GetMapping
    public ApiResponse<List<PostResponse>> findAll() {

        return ApiResponse.success(postService.findAll());
    }

    // 게시글 상세 조회
    @GetMapping("/{id}")
    public ApiResponse<PostResponse> findById(
            @PathVariable("id") Long id
    ) {

        return ApiResponse.success(postService.findById(id));
    }

    // 게시글 수정
    @PutMapping("/{id}")
    public ApiResponse<PostResponse> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody PostUpdateRequest request, Authentication auth
    ) {

        return ApiResponse.success(
                postService.update(id, request, auth)
        );
    }

    // 게시글 삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id, Authentication auth
    ) {

        postService.delete(id, auth);

        return ResponseEntity.noContent().build();
    }
}
