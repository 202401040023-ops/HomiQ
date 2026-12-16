package com.backend.servicecategory.dto;

public record AvailableServiceResponse(
        Long id,
        String name,
        String description,
        int providerCount) {
}
