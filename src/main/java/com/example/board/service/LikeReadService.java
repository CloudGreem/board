package com.example.board.service;

import com.example.board.repository.CommentLikeRepository;
import com.example.board.repository.PostLikeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class LikeReadService {
    private final PostLikeRepository posts;
    private final CommentLikeRepository comments;

    public record Stats(Map<Long, Long> counts, Set<Long> likedIds) {
        public long count(Long id) { return counts.getOrDefault(id, 0L); }
        public boolean liked(Long id) { return likedIds.contains(id); }
    }

    private Stats stats(List<Object[]> rows, List<Long> liked) {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : rows) counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        return new Stats(counts, new HashSet<>(liked));
    }

    public Stats posts(List<Long> ids, Long member) {
        return ids.isEmpty() ? new Stats(Map.of(), Set.of()) : stats(posts.counts(ids), posts.liked(member, ids));
    }

    public Stats comments(List<Long> ids, Long member) {
        return ids.isEmpty() ? new Stats(Map.of(), Set.of()) : stats(comments.counts(ids), comments.liked(member, ids));
    }
}
