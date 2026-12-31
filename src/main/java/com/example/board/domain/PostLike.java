package com.example.board.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import java.time.LocalDateTime;

@Entity
@Table(name = "post_likes", indexes = @Index(name = "ix_post_likes_target", columnList = "post_id,member_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostLike {
    @EmbeddedId
    @AttributeOverrides({
            @AttributeOverride(name = "memberId", column = @Column(name = "member_id")),
            @AttributeOverride(name = "targetId", column = @Column(name = "post_id"))
    })
    private LikeKey id;

    @MapsId("memberId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @MapsId("targetId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Post post;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public PostLike(Member member, Post post) {
        this.member = member;
        this.post = post;
        id = new LikeKey(member.getId(), post.getId());
        createdAt = LocalDateTime.now();
    }
}
