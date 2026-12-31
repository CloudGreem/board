package com.example.board.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import java.time.LocalDateTime;

@Entity
@Table(name = "comment_likes", indexes = @Index(name = "ix_comment_likes_target", columnList = "comment_id,member_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CommentLike {
    @EmbeddedId
    @AttributeOverrides({
            @AttributeOverride(name = "memberId", column = @Column(name = "member_id")),
            @AttributeOverride(name = "targetId", column = @Column(name = "comment_id"))
    })
    private LikeKey id;

    @MapsId("memberId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @MapsId("targetId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comment_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Comment comment;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public CommentLike(Member member, Comment comment) {
        this.member = member;
        this.comment = comment;
        id = new LikeKey(member.getId(), comment.getId());
        createdAt = LocalDateTime.now();
    }
}
