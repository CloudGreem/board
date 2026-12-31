package com.example.board.dto;

import jakarta.validation.constraints.*;

public record CommentCreateRequest(@NotBlank @Size(max = 500) String content, Long parentId) {}
