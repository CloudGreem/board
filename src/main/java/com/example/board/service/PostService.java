package com.example.board.service;

import com.example.board.domain.Post;
import com.example.board.dto.PostCreateRequest;
import com.example.board.dto.PostUpdateRequest;
import com.example.board.dto.PostResponse;
import com.example.board.exception.PostNotFoundException;
import com.example.board.repository.PostRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;
import com.example.board.dto.PageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    public PageResponse<PostResponse> page(PageRequest page) {
        return PageResponse.from(postRepository.findAll(page.withSort(NEWEST)).map(PostResponse::from));
    }

    // 게시글 생성
    @Transactional
    public PostResponse create(PostCreateRequest request) {

        Post post = new Post(
                request.getTitle(),
                request.getContent()
        );

        Post savedPost = postRepository.save(post);

        return PostResponse.from(savedPost);
    }

    // 전체 게시글 조회
    public List<PostResponse> findAll() {

        return postRepository.findAll(NEWEST)
                .stream()
                .map(PostResponse::from)
                .toList();
    }

    // 게시글 상세 조회
    public PostResponse findById(Long id) {

        Post post = getPost(id);

        return PostResponse.from(post);
    }

    // 게시글 수정
    @Transactional
    public PostResponse update(
            Long id,
            PostUpdateRequest request
    ) {

        Post post = getPost(id);

        post.update(
                request.getTitle(),
                request.getContent()
        );

        postRepository.flush();

        return PostResponse.from(post);
    }

    // 게시글 삭제
    @Transactional
    public void delete(Long id) {

        Post post = getPost(id);

        postRepository.delete(post);
    }

    // 공통 게시글 조회
    private Post getPost(Long id) {

        return postRepository.findById(id)
                .orElseThrow(
                        () -> new PostNotFoundException(id)
                );
    }
}
