package com.example.board.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Entity
@Table(name = "comments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id", updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Comment parent;

    @Column(nullable = false, length = 500)
    private String content;
    @Column(nullable = false)
    private boolean deleted;
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public Comment(Post post, Comment parent, String content) {
        this.post = post;
        this.parent = parent;
        this.content = content;
        createdAt = updatedAt = LocalDateTime.now();
    }

    public void update(String content) {
        if (deleted) throw new IllegalStateException();
        this.content = content;
        updatedAt = LocalDateTime.now();
    }

    public void delete() {
        deleted = true;
        updatedAt = LocalDateTime.now();
    }
}
