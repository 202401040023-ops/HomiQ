package com.backend.servicecategory.repository;

import com.backend.servicecategory.entity.ServiceCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceCategoryRepository
        extends JpaRepository<ServiceCategory, Long> {

    boolean existsByNameIgnoreCase(String name);
}