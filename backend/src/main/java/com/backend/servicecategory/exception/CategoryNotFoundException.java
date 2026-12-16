package com.backend.servicecategory.exception;

public class CategoryNotFoundException extends RuntimeException {

    public CategoryNotFoundException(Long id) {
        super("Service category not found with ID: " + id);
    }
}