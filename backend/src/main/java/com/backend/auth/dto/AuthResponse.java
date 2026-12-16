package com.backend.auth.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        Long id,
        String name,
        String email,
        java.util.Set<String> roles,
        String accountStatus
) {
}
