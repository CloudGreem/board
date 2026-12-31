package com.example.board.dto;

import com.example.board.domain.Member;
import java.time.LocalDateTime;

public record MemberResponse(Long id, String username, String displayName,
                             Member.Role role, Member.Status status,
                             LocalDateTime createdAt, LocalDateTime updatedAt) {
    public static MemberResponse from(Member member) {
        return new MemberResponse(member.getId(), member.getUsername(), member.getDisplayName(),
                member.getRole(), member.getStatus(), member.getCreatedAt(), member.getUpdatedAt());
    }
}
