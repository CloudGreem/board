package com.example.board.repository;

import com.example.board.domain.Member;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByUsernameKey(String usernameKey);
    boolean existsByUsernameKey(String usernameKey);
    Optional<Member> findByLegacyAdminKey(Byte legacyAdminKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.id = :id")
    Optional<Member> lockById(@Param("id") Long id);
}
