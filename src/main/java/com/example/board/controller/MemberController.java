package com.example.board.controller;

import com.example.board.dto.ApiResponse;
import com.example.board.dto.MemberRequests;
import com.example.board.dto.MemberResponse;
import com.example.board.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/v2/members")
@RequiredArgsConstructor
public class MemberController {
    private final MemberService service;

    @PostMapping
    @Operation(summary = "회원 가입")
    @SecurityRequirements
    public ResponseEntity<ApiResponse<MemberResponse>> register(@Valid @RequestBody MemberRequests.Register request) {
        var member = service.register(request);
        return ResponseEntity.created(URI.create("/api/v2/members/" + member.id()))
                .body(ApiResponse.success(member));
    }

    @GetMapping("/me")
    public ApiResponse<MemberResponse> me(Authentication auth) {
        return ApiResponse.success(service.me(auth));
    }

    @GetMapping("/{memberId}")
    public ApiResponse<MemberResponse> get(Authentication auth, @PathVariable Long memberId) {
        return ApiResponse.success(service.get(auth, memberId));
    }

    @PutMapping("/me")
    public ApiResponse<MemberResponse> update(Authentication auth, @Valid @RequestBody MemberRequests.Profile request) {
        return ApiResponse.success(service.update(auth, request));
    }

    @PutMapping("/me/password")
    public ResponseEntity<Void> password(Authentication auth, @Valid @RequestBody MemberRequests.Password request) {
        service.changePassword(auth, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deactivate(Authentication auth) {
        service.deactivateMe(auth);
        return ResponseEntity.noContent().build();
    }
}
