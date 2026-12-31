package com.example.board.dto;

import jakarta.validation.constraints.*;

public record CommentUpdateRequest(@NotBlank @Size(max = 500) String content) {}
