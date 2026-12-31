package com.example.board.repository;

import com.example.board.domain.Comment;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Comment c where c.id = :id and c.deleted = false")
    Optional<Comment> lockActive(Long id);

    @Query("""
            select c from Comment c
            where c.post.id = :postId and c.parent is null
              and (c.deleted = false or exists (
                select r.id from Comment r where r.parent = c and r.deleted = false
              ))
            order by c.createdAt, c.id
            """)
    Page<Comment> roots(Long postId, Pageable pageable);

    @Query("""
            select r from Comment r join fetch r.parent
            where r.post.id = :postId and r.parent.id in :ids and r.deleted = false
            order by r.createdAt, r.id
            """)
    List<Comment> replies(Long postId, List<Long> ids);
}
