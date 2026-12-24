package com.gym.crm.web.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(
        @NotBlank(message = "Username is required")
        String username,

        @NotBlank(message = "Old password is required")
        String oldPassword,

        @NotBlank(message = "New password is required")
        String newPassword
) {
    @Override
    public String toString() {
        return "ChangePasswordRequest[username=" + username
                + ", oldPassword=[PROTECTED], newPassword=[PROTECTED]]";
    }
}