package com.example.board.repository;

import com.example.board.domain.Comment;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

import java.util.List;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Comment c where c.id = :id and c.deleted = false")
    Optional<Comment> lockActive(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Comment c where c.id = :id and c.post.id = :postId and c.deleted = false")
    Optional<Comment> lockActiveInPost(@Param("postId") Long postId, @Param("id") Long id);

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


    // Keep a deleted node only when it is an ancestor of an active node.
    // Five nested EXISTS are sufficient because writes enforce maximum depth 5.
    String VISIBLE = "(c.deleted = false or exists (select d1.id from Comment d1 where d1.parent = c and d1.post.id = :postId and (d1.deleted = false or exists (select d2.id from Comment d2 where d2.parent = d1 and d2.post.id = :postId and (d2.deleted = false or exists (select d3.id from Comment d3 where d3.parent = d2 and d3.post.id = :postId and (d3.deleted = false or exists (select d4.id from Comment d4 where d4.parent = d3 and d4.post.id = :postId and (d4.deleted = false or exists (select d5.id from Comment d5 where d5.parent = d4 and d5.post.id = :postId and (d5.deleted = false)))))))))))";
    String SCOPE = " c.post.id = :postId and ((:parentId is null and c.parent is null) or c.parent.id = :parentId) and ";

    @Query(value = "select c from Comment c left join fetch c.parent left join fetch c.author where "
            + SCOPE + VISIBLE + " order by c.createdAt, c.id",
            countQuery = "select count(c) from Comment c where " + SCOPE + VISIBLE)
    Page<Comment> visiblePage(@Param("postId") Long postId, @Param("parentId") Long parentId, Pageable page);

    @Query("select count(c) from Comment c where c.post.id = :postId and c.id = :id and " + VISIBLE)
    long countVisible(@Param("postId") Long postId, @Param("id") Long id);

    @Query("select distinct c.parent.id from Comment c where c.post.id = :postId and c.parent.id in :ids and " + VISIBLE)
    List<Long> visibleParentIds(@Param("postId") Long postId, @Param("ids") List<Long> ids);
}
