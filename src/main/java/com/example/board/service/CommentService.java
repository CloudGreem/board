package com.example.board.service;

import com.example.board.domain.Comment;
import com.example.board.domain.Post;
import com.example.board.dto.CommentResponse;
import com.example.board.dto.PageResponse;
import com.example.board.exception.ApiException;
import com.example.board.exception.PostNotFoundException;
import com.example.board.repository.CommentRepository;
import com.example.board.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {
    private final PostRepository posts;
    private final CommentRepository comments;

    private Post post(Long id) {
        return posts.findById(id).orElseThrow(() -> new PostNotFoundException(id));
    }

    private ApiException missing() {
        return new ApiException(NOT_FOUND, "COMMENT_NOT_FOUND", "댓글을 찾을 수 없습니다.");
    }

    private Comment active(Long postId, Long id, boolean lock) {
        post(postId);
        return (lock ? comments.lockActive(id) : comments.findById(id))
                .filter(c -> !c.isDeleted() && postId.equals(c.getPost().getId()))
                .orElseThrow(this::missing);
    }

    @Transactional
    public CommentResponse create(Long postId, Long parentId, String content) {
        Post post = post(postId);
        Comment parent = null;
        if (parentId != null) {
            parent = comments.lockActive(parentId).orElseThrow(this::missing);
            if (parent.getParent() != null || !postId.equals(parent.getPost().getId())) {
                throw new ApiException(BAD_REQUEST, "INVALID_PARENT", "같은 게시글의 일반 댓글만 부모로 지정할 수 있습니다.");
            }
        }
        return CommentResponse.from(comments.save(new Comment(post, parent, content)));
    }

    public PageResponse<CommentResponse> list(Long postId, Pageable page) {
        post(postId);
        var roots = comments.roots(postId, page);
        if (roots.isEmpty()) return PageResponse.from(roots.map(CommentResponse::from));

        var ids = roots.stream().map(Comment::getId).toList();
        var replies = comments.replies(postId, ids).stream()
                .map(CommentResponse::from)
                .collect(Collectors.groupingBy(CommentResponse::parentId));
        return PageResponse.from(roots.map(c ->
                CommentResponse.from(c, replies.getOrDefault(c.getId(), List.of()))));
    }

    public CommentResponse get(Long postId, Long id) {
        return CommentResponse.from(active(postId, id, false));
    }

    @Transactional
    public CommentResponse update(Long postId, Long id, String content) {
        Comment comment = active(postId, id, true);
        comment.update(content);
        return CommentResponse.from(comment);
    }

    @Transactional
    public void delete(Long postId, Long id) {
        active(postId, id, true).delete();
    }
}
