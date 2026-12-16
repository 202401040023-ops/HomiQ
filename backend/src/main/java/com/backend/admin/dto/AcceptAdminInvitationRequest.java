package com.backend.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AcceptAdminInvitationRequest(
        @NotBlank String token,
        @Size(max = 100) String name,
        @Size(max = 15) String phone,
        @Size(min = 8, max = 72) String password) {
}
