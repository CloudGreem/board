package com.example.board.config;

import com.example.board.domain.Member;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;

/** An authenticated database member, distinct from temporary v1 in-memory users. */
public final class MemberPrincipal extends User {
    private final Long memberId;

    public MemberPrincipal(Member member) {
        super(member.getUsername(), member.getPasswordHash(),
                member.getStatus() == Member.Status.ACTIVE, true, true, true,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        this.memberId = member.getId();
    }

    public Long memberId() { return memberId; }
}
