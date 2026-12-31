package com.example.board.controller;

import com.example.board.dto.ApiResponse;
import com.example.board.dto.MemberResponse;
import com.example.board.dto.PageResponse;
import com.example.board.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v2/admin/members")
@RequiredArgsConstructor
public class MemberAdminController {
    private final MemberService service;

    @GetMapping
    public ApiResponse<PageResponse<MemberResponse>> list(Authentication auth,
            @RequestParam(required = false) String page, @RequestParam(required = false) String size) {
        return ApiResponse.success(service.list(auth, Paging.parse(page, size)));
    }

    @GetMapping("/{memberId}")
    public ApiResponse<MemberResponse> get(Authentication auth, @PathVariable Long memberId) {
        return ApiResponse.success(service.adminGet(auth, memberId));
    }

    @DeleteMapping("/{memberId}")
    public ResponseEntity<Void> deactivate(Authentication auth, @PathVariable Long memberId) {
        service.deactivate(auth, memberId);
        return ResponseEntity.noContent().build();
    }
}
