package com.example.board.service;

import com.example.board.domain.*;
import com.example.board.dto.*;
import com.example.board.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostV2Service {
    private final PostRepository posts;
    private final BoardTargets targets;
    private final MemberService members;
    private final LikeReadService likes;

    public PageResponse<PostV2Response> page(Authentication auth, PageRequest page) {
        Member actor = members.readActor(auth);
        var rows = posts.pageWithAuthor(page.withSort(Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        var stats = likes.posts(rows.stream().map(Post::getId).toList(), actor.getId());
        return PageResponse.from(rows.map(p -> PostV2Response.from(p, stats.count(p.getId()), stats.liked(p.getId()))));
    }

    private PostV2Response response(Post post, Member actor) {
        var stats = likes.posts(List.of(post.getId()), actor.getId());
        return PostV2Response.from(post, stats.count(post.getId()), stats.liked(post.getId()));
    }

    public PostV2Response get(Authentication auth, Long id) {
        Member actor = members.readActor(auth);
        return response(targets.post(id, false), actor);
    }

    @Transactional
    public PostV2Response create(Authentication auth, BoardV2Requests.Post request) {
        Member actor = members.writeActor(auth);
        return response(posts.save(new Post(request.getTitle(), request.getContent(), actor)), actor);
    }

    @Transactional
    public PostV2Response update(Authentication auth, Long id, BoardV2Requests.Post request) {
        Member actor = members.writeActor(auth);
        Post post = targets.post(id, true);
        targets.requireOwner(actor, post.getAuthor());
        post.update(request.getTitle(), request.getContent());
        posts.flush();
        return response(post, actor);
    }

    @Transactional
    public void delete(Authentication auth, Long id) {
        Member actor = members.writeActor(auth);
        Post post = targets.post(id, true);
        targets.requireOwner(actor, post.getAuthor());
        posts.delete(post);
    }
}
