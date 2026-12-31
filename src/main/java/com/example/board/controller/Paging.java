package com.example.board.controller;

import com.example.board.exception.ApiException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

final class Paging {
    private Paging() {}

    static PageRequest parse(String page, String size) {
        try {
            int number = page == null ? 0 : Integer.parseInt(page);
            int limit = size == null ? 10 : Integer.parseInt(size);
            if (number >= 0 && limit >= 1 && limit <= 100) {
                return PageRequest.of(number, limit);
            }
        } catch (NumberFormatException ignored) {
            // Numeric and range errors share the same response.
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER",
                "page는 0 이상, size는 1~100 사이의 정수여야 합니다.");
    }
}
