package com.backend.servicecategory.service;

import com.backend.servicecategory.dto.CategoryResponse;
import com.backend.servicecategory.dto.CreateCategoryRequest;
import com.backend.servicecategory.entity.ServiceCategory;
import com.backend.servicecategory.exception.CategoryNotFoundException;
import com.backend.servicecategory.repository.ServiceCategoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ServiceCategoryService {

    private final ServiceCategoryRepository repository;

    public ServiceCategoryService(ServiceCategoryRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CategoryResponse create(CreateCategoryRequest request) {
        String name = request.getName().trim();

        if (repository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException(
                    "A category with this name already exists"
            );
        }

        ServiceCategory category = new ServiceCategory();
        category.setName(name);
        category.setDescription(normalizeDescription(
                request.getDescription()
        ));

        return toResponse(repository.save(category));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getAll() {
        return repository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getById(Long id) {
        return toResponse(findCategory(id));
    }

    @Transactional
    public CategoryResponse update(
            Long id,
            CreateCategoryRequest request
    ) {
        ServiceCategory category = findCategory(id);
        String name = request.getName().trim();

        boolean duplicate = repository.existsByNameIgnoreCase(name)
                && !category.getName().equalsIgnoreCase(name);

        if (duplicate) {
            throw new IllegalArgumentException(
                    "A category with this name already exists"
            );
        }

        category.setName(name);
        category.setDescription(normalizeDescription(
                request.getDescription()
        ));

        return toResponse(repository.save(category));
    }

    @Transactional
    public void delete(Long id) {
        ServiceCategory category = findCategory(id);
        repository.delete(category);
    }

    private ServiceCategory findCategory(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }

    private CategoryResponse toResponse(ServiceCategory category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.isActive(),
                category.getCreatedAt()
        );
    }
}