package com.backend.provider.dto;

public record AvailableProviderResponse(
        Long id,
        String name,
        String skills,
        int experienceYears) {
}
