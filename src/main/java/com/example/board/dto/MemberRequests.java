package com.example.board.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

public final class MemberRequests {
    private MemberRequests() {}

    // Reject only unknown fields on new member DTOs, without changing v1 JSON behavior.
    public abstract static class StrictRequest {
        private boolean unknown;

        @JsonAnySetter
        public void unknownField(String name, Object ignored) {
            unknown = true;
        }

        @AssertTrue(message = "허용되지 않는 요청 필드가 있습니다.")
        public boolean isKnownFields() { return !unknown; }
    }

    @Getter @Setter
    public static class Register extends StrictRequest {
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_]{3,30}")
        private String username;
        @NotBlank @Size(max = 50)
        private String displayName;
        @NotBlank @Size(min = 12, max = 72)
        private String password;
    }

    @Getter @Setter
    public static class Profile extends StrictRequest {
        @NotBlank @Size(max = 50)
        private String displayName;
    }

    @Getter @Setter
    public static class Password extends StrictRequest {
        @NotBlank @Size(max = 72)
        private String currentPassword;
        @NotBlank @Size(min = 12, max = 72)
        private String newPassword;
    }
}
