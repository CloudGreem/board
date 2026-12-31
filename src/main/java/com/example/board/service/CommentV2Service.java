package com.example.board.service;

import com.example.board.domain.*;
import com.example.board.dto.*;
import com.example.board.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentV2Service {
    private final CommentRepository comments;
    private final BoardTargets targets;
    private final MemberService members;
    private final LikeReadService likes;

    public PageResponse<CommentV2Response> list(Authentication auth, Long postId, Long parentId, PageRequest page) {
        Member actor = members.readActor(auth);
        targets.post(postId, false);
        if (parentId != null && comments.countVisible(postId, parentId) == 0) throw BoardTargets.missingComment();
        var rows = comments.visiblePage(postId, parentId, page);
        List<Long> ids = rows.stream().map(Comment::getId).toList();
        var stats = likes.comments(ids, actor.getId());
        Set<Long> parents = ids.isEmpty() ? Set.of() : new HashSet<>(comments.visibleParentIds(postId, ids));
        return PageResponse.from(rows.map(c -> CommentV2Response.from(c, stats.count(c.getId()),
                stats.liked(c.getId()), parents.contains(c.getId()))));
    }

    private CommentV2Response response(Comment comment, Member actor) {
        var ids = List.of(comment.getId());
        var stats = likes.comments(ids, actor.getId());
        boolean children = !comments.visibleParentIds(comment.getPost().getId(), ids).isEmpty();
        return CommentV2Response.from(comment, stats.count(comment.getId()), stats.liked(comment.getId()), children);
    }

    public CommentV2Response get(Authentication auth, Long postId, Long id) {
        Member actor = members.readActor(auth);
        targets.post(postId, false);
        return response(targets.activeComment(postId, id, false), actor);
    }

    @Transactional
    public CommentV2Response create(Authentication auth, Long postId, BoardV2Requests.CommentCreate request) {
        Member actor = members.writeActor(auth);
        Post post = targets.post(postId, true);
        Comment parent = targets.parent(postId, request.getParentId(), 5);
        return response(comments.save(new Comment(post, parent, request.getContent(), actor)), actor);
    }

    @Transactional
    public CommentV2Response update(Authentication auth, Long postId, Long id, BoardV2Requests.CommentUpdate request) {
        Member actor = members.writeActor(auth);
        targets.post(postId, true);
        Comment comment = targets.activeComment(postId, id, true);
        targets.requireOwner(actor, comment.getAuthor());
        comment.update(request.getContent());
        comments.flush();
        return response(comment, actor);
    }

    @Transactional
    public void delete(Authentication auth, Long postId, Long id) {
        Member actor = members.writeActor(auth);
        targets.post(postId, true);
        Comment comment = targets.activeComment(postId, id, true);
        targets.requireOwner(actor, comment.getAuthor());
        targets.deleteComment(comment);
    }
}
