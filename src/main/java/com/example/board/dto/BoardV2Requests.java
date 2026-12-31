package com.example.board.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

public final class BoardV2Requests {
    private BoardV2Requests() {}

    @Getter @Setter
    public static class Post extends MemberRequests.StrictRequest {
        @NotBlank @Size(max = 100)
        private String title;
        @NotBlank @Size(max = 200)
        private String content;
    }

    @Getter @Setter
    public static class CommentCreate extends MemberRequests.StrictRequest {
        @NotBlank @Size(max = 500)
        private String content;
        private Long parentId;
    }

    @Getter @Setter
    public static class CommentUpdate extends MemberRequests.StrictRequest {
        @NotBlank @Size(max = 500)
        private String content;
    }
}
