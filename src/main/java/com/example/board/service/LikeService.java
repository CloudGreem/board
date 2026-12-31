package com.example.board.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Normal API calls enter without an outer transaction. A conflict retry starts a fresh transaction. */
@Service
@RequiredArgsConstructor
public class LikeService {
    private final LikeTransactions writes;

    public void post(Authentication auth, Long postId, boolean set) {
        retryDuplicate(() -> writes.post(auth, postId, set));
    }

    public void comment(Authentication auth, Long postId, Long commentId, boolean set) {
        retryDuplicate(() -> writes.comment(auth, postId, commentId, set));
    }

    private void retryDuplicate(Runnable operation) {
        boolean outer = TransactionSynchronizationManager.isActualTransactionActive();
        try {
            operation.run();
        } catch (LikeTransactions.DuplicateLike failure) {
            if (outer) throw failure;
            // The previous service transaction has rolled back. Recheck actor, target and like state.
            operation.run();
        }
    }
}
