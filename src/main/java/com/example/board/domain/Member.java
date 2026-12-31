package com.example.board.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "members", uniqueConstraints = {
        @UniqueConstraint(name = "uk_member_username_key", columnNames = "username_key"),
        @UniqueConstraint(name = "uk_member_legacy_admin", columnNames = "legacy_admin_key")
}, indexes = @Index(name = "ix_member_created", columnList = "created_at,id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member {

    public enum Role { USER, ADMIN }
    public enum Status { ACTIVE, INACTIVE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 191, updatable = false)
    private String username;
    @Column(name = "username_key", nullable = false, length = 191, updatable = false)
    private String usernameKey;
    @Column(nullable = false, length = 50)
    private String displayName;
    @Column(length = 100)
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16, updatable = false)
    private Role role;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private Status status;
    @Column(updatable = false)
    private Byte legacyAdminKey;
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private Member(String username, String usernameKey, String displayName,
                   String passwordHash, Role role, Byte legacyAdminKey) {
        this.username = username;
        this.usernameKey = usernameKey;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.legacyAdminKey = legacyAdminKey;
        this.status = Status.ACTIVE;
        createdAt = updatedAt = LocalDateTime.now();
    }

    public static Member user(String username, String displayName, String hash) {
        return new Member(username, username, displayName, hash, Role.USER, null);
    }

    public static Member environmentAdmin(String username, String usernameKey) {
        return new Member(username, usernameKey, "Administrator", null, Role.ADMIN, (byte) 1);
    }

    public void updateDisplayName(String name) {
        requireActiveUser();
        displayName = name;
        updatedAt = LocalDateTime.now();
    }

    public void changePassword(String hash) {
        requireActiveUser();
        passwordHash = hash;
        updatedAt = LocalDateTime.now();
    }

    public void deactivate() {
        if (role != Role.USER) throw new IllegalStateException("Cannot deactivate administrator");
        if (status == Status.ACTIVE) {
            status = Status.INACTIVE;
            updatedAt = LocalDateTime.now();
        }
    }

    private void requireActiveUser() {
        if (role != Role.USER || status != Status.ACTIVE) {
            throw new IllegalStateException("Only active user may be changed");
        }
    }
}
