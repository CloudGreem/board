package com.example.board.repository;

import com.example.board.domain.CommentLike;
import com.example.board.domain.LikeKey;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface CommentLikeRepository extends JpaRepository<CommentLike, LikeKey> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from CommentLike l where l.id = :key")
    Optional<CommentLike> lockByKey(@Param("key") LikeKey key);

    @Query("select l.id.targetId, count(l) from CommentLike l where l.id.targetId in :ids group by l.id.targetId")
    List<Object[]> counts(@Param("ids") List<Long> ids);

    @Query("select l.id.targetId from CommentLike l where l.id.memberId = :member and l.id.targetId in :ids")
    List<Long> liked(@Param("member") Long member, @Param("ids") List<Long> ids);


    @Modifying
    @Query("delete from CommentLike l where l.id.targetId = :id")
    int removeAllForComment(@Param("id") Long id);
}
