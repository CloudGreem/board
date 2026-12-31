package com.example.board.repository;

import com.example.board.domain.LikeKey;
import com.example.board.domain.PostLike;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PostLikeRepository extends JpaRepository<PostLike, LikeKey> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from PostLike l where l.id = :key")
    Optional<PostLike> lockByKey(@Param("key") LikeKey key);

    @Query("select l.id.targetId, count(l) from PostLike l where l.id.targetId in :ids group by l.id.targetId")
    List<Object[]> counts(@Param("ids") List<Long> ids);

    @Query("select l.id.targetId from PostLike l where l.id.memberId = :member and l.id.targetId in :ids")
    List<Long> liked(@Param("member") Long member, @Param("ids") List<Long> ids);

}
