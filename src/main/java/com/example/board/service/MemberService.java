package com.example.board.service;

import com.example.board.config.MemberPrincipal;
import com.example.board.domain.Member;
import com.example.board.dto.MemberRequests;
import com.example.board.dto.MemberResponse;
import com.example.board.dto.PageResponse;
import com.example.board.exception.ApiException;
import com.example.board.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {
    private final MemberRepository members;
    private final PasswordEncoder encoder;
    private final InMemoryUserDetailsManager legacyUsers;

    private static String key(String username) {
        return username.toLowerCase(Locale.ROOT);
    }

    @Transactional
    public void initializeAdmin(String username) {
        String normalized = key(username);
        if (username.isBlank() || username.length() > 191 || normalized.length() > 191) {
            throw new IllegalStateException("Environment administrator name is incompatible with member schema");
        }
        var existing = members.findByLegacyAdminKey((byte) 1);
        if (existing.isPresent()) {
            Member admin = existing.get();
            if (!admin.getUsername().equals(username) || !admin.getUsernameKey().equals(normalized)
                    || admin.getRole() != Member.Role.ADMIN || admin.getStatus() != Member.Status.ACTIVE) {
                throw new IllegalStateException("Environment administrator identity changed; explicit migration required");
            }
            return;
        }
        if (members.existsByUsernameKey(normalized)) {
            throw new IllegalStateException("Environment administrator name already reserved");
        }
        members.saveAndFlush(Member.environmentAdmin(username, normalized));
    }

    public UserDetails loadDatabaseUser(String username) {
        if (username == null || username.length() > 191) throw new UsernameNotFoundException("Unknown user");
        return members.findByUsernameKey(key(username))
                .filter(m -> m.getRole() == Member.Role.USER)
                .map(MemberPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }

    @Transactional
    public MemberResponse register(MemberRequests.Register request) {
        String normalized = key(request.getUsername());
        requirePassword(request.getPassword());
        if (legacyUsers.userExists(normalized) || members.existsByUsernameKey(normalized)) throw duplicate();
        try {
            return MemberResponse.from(members.saveAndFlush(Member.user(normalized,
                    request.getDisplayName(), encoder.encode(request.getPassword()))));
        } catch (DataIntegrityViolationException ex) {
            if (violates(ex, "uk_member_username_key")) throw duplicate();
            throw ex;
        }
    }

    // Only the named unique constraint is treated as a duplicate username.
    public static boolean violates(Throwable error, String constraint) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
                String name = violation.getConstraintName();
                if (name != null) {
                    String normalized = name.replace("\"", "").replace("`", "").toLowerCase(Locale.ROOT);
                    String simple = normalized.substring(normalized.lastIndexOf('.') + 1);
                    if (simple.equals(constraint) || simple.matches(constraint + "_index_[a-z0-9]+")) return true;
                }
            }
        }
        return false;
    }

    private static void requirePassword(String password) {
        if (password == null || password.isBlank() || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "비밀번호 길이가 올바르지 않습니다.");
        }
    }

    private Member actor(Authentication auth, boolean lock) {
        if (auth == null || !auth.isAuthenticated()) throw unauthorized();
        Member identity;
        if (auth.getPrincipal() instanceof MemberPrincipal principal) {
            identity = (lock ? members.lockById(principal.memberId()) : members.findById(principal.memberId()))
                    .orElseThrow(MemberService::unauthorized);
            if (identity.getRole() != Member.Role.USER
                    || !identity.getUsernameKey().equals(key(auth.getName()))) throw unauthorized();
        } else if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            identity = members.findByLegacyAdminKey((byte) 1)
                    .filter(m -> m.getUsernameKey().equals(key(auth.getName())))
                    .orElseThrow(MemberService::forbidden);
        } else {
            throw forbidden();
        }
        if (lock && identity.getRole() == Member.Role.ADMIN) {
            identity = members.lockById(identity.getId()).orElseThrow(MemberService::unauthorized);
        }
        if (identity.getStatus() != Member.Status.ACTIVE) throw unauthorized();
        return identity;
    }

    public Member readActor(Authentication auth) {
        return actor(auth, false);
    }

    @Transactional
    public Member writeActor(Authentication auth) {
        return actor(auth, true);
    }

    @Transactional
    public Member writeAdmin(Authentication auth) {
        Member member = actor(auth, true);
        if (member.getRole() != Member.Role.ADMIN) throw forbidden();
        return member;
    }

    private Member admin(Authentication auth) {
        Member actor = actor(auth, false);
        if (actor.getRole() != Member.Role.ADMIN) throw forbidden();
        return actor;
    }

    private Member ownUser(Authentication auth) {
        Member actor = actor(auth, true);
        if (actor.getRole() != Member.Role.USER) throw forbidden();
        return actor;
    }

    public MemberResponse me(Authentication auth) {
        return MemberResponse.from(actor(auth, false));
    }

    public MemberResponse get(Authentication auth, Long id) {
        Member actor = actor(auth, false);
        if (actor.getRole() != Member.Role.ADMIN && !Objects.equals(actor.getId(), id)) throw forbidden();
        return MemberResponse.from(members.findById(id).orElseThrow(MemberService::missing));
    }

    @Transactional
    public MemberResponse update(Authentication auth, MemberRequests.Profile request) {
        Member member = ownUser(auth);
        member.updateDisplayName(request.getDisplayName());
        return MemberResponse.from(member);
    }

    @Transactional
    public void changePassword(Authentication auth, MemberRequests.Password request) {
        Member member = ownUser(auth);
        requirePassword(request.getNewPassword());
        if (request.getCurrentPassword().getBytes(StandardCharsets.UTF_8).length > 72
                || !encoder.matches(request.getCurrentPassword(), member.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CURRENT_PASSWORD", "현재 비밀번호가 올바르지 않습니다.");
        }
        member.changePassword(encoder.encode(request.getNewPassword()));
    }

    @Transactional
    public void deactivateMe(Authentication auth) {
        ownUser(auth).deactivate();
    }

    public PageResponse<MemberResponse> list(Authentication auth, PageRequest page) {
        admin(auth);
        return PageResponse.from(members.findAll(page.withSort(Sort.by("createdAt", "id")))
                .map(MemberResponse::from));
    }

    public MemberResponse adminGet(Authentication auth, Long id) {
        admin(auth);
        return MemberResponse.from(members.findById(id).orElseThrow(MemberService::missing));
    }

    @Transactional
    public void deactivate(Authentication auth, Long id) {
        admin(auth);
        Member target = members.lockById(id).orElseThrow(MemberService::missing);
        if (target.getRole() != Member.Role.USER) throw forbidden();
        target.deactivate();
    }

    private static ApiException duplicate() {
        return new ApiException(HttpStatus.CONFLICT, "USERNAME_ALREADY_EXISTS", "사용할 수 없는 사용자 이름입니다.");
    }

    private static ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "접근 권한이 없습니다.");
    }

    private static ApiException unauthorized() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "인증이 필요합니다.");
    }

    private static ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "회원을 찾을 수 없습니다.");
    }
}
