package com.example.board.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Map;

@Getter
@AllArgsConstructor
public class ApiErrorResponse {

    private boolean success;
    private String code;
    private String message;
    private Map<String, String> errors;

    public static ApiErrorResponse fail(
            String code,
            String message
    ) {
        return new ApiErrorResponse(
                false,
                code,
                message,
                Map.of()
        );
    }
}