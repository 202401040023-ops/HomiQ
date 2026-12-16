package com.backend.provider.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record ProviderRegisterRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(max = 20) String phone,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 20) String mobileNumber,
        @NotBlank @Size(max = 1000) String skills,
        @PositiveOrZero int experienceYears,
        @NotBlank @Size(max = 500) String address,
        Set<Long> categoryIds
) {
}
