package com.backend.servicecategory.service;

import com.backend.customer.AccountStatus;
import com.backend.customer.Customer;
import com.backend.customer.RoleName;
import com.backend.provider.ProviderProfile;
import com.backend.provider.ProviderProfileRepository;
import com.backend.provider.dto.AvailableProviderResponse;
import com.backend.servicecategory.dto.AvailableServiceResponse;
import com.backend.servicecategory.entity.ServiceCategory;
import com.backend.servicecategory.repository.ServiceCategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ServiceAvailabilityService {

    private final ServiceCategoryRepository categoryRepository;
    private final ProviderProfileRepository providerProfileRepository;

    public ServiceAvailabilityService(
            ServiceCategoryRepository categoryRepository,
            ProviderProfileRepository providerProfileRepository) {
        this.categoryRepository = categoryRepository;
        this.providerProfileRepository = providerProfileRepository;
    }

    @Transactional(readOnly = true)
    public List<AvailableServiceResponse> getAvailableServices() {
        return categoryRepository.findAll().stream()
                .filter(ServiceCategory::isActive)
                .map(category -> new AvailableServiceResponse(
                        category.getId(),
                        category.getName(),
                        category.getDescription(),
                        getAvailableProviders(category).size()))
                .filter(response -> response.providerCount() > 0)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AvailableProviderResponse> getAvailableProviders(
            Long categoryId) {
        ServiceCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Service category not found"));
        if (!category.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This service is not currently offered");
        }
        return getAvailableProviders(category).stream()
                .map(profile -> new AvailableProviderResponse(
                        profile.getCustomer().getId(),
                        profile.getCustomer().getName(),
                        profile.getSkills(),
                        profile.getExperienceYears()))
                .toList();
    }

    public boolean isEligibleProvider(
            Customer provider,
            ServiceCategory category) {
        if (provider == null
                || provider.getRoles().stream().noneMatch(
                        role -> role.getName() == RoleName.SERVICE_PROVIDER)
                || !isEligibleStatus(provider.getAccountStatus())) {
            return false;
        }
        return providerProfileRepository.findByCustomer(provider)
                .map(profile -> profile.isAvailableForBookings()
                        && profile.getCategories().stream()
                        .anyMatch(item -> item.getId().equals(category.getId())))
                .orElse(false);
    }

    public boolean hasAvailableProvider(ServiceCategory category) {
        return !getAvailableProviders(category).isEmpty();
    }

    private List<ProviderProfile> getAvailableProviders(
            ServiceCategory category) {
        return providerProfileRepository.findAll().stream()
                .filter(profile -> profile.isAvailableForBookings())
                .filter(profile -> isEligibleStatus(
                        profile.getCustomer().getAccountStatus()))
                .filter(profile -> profile.getCustomer().getRoles().stream()
                        .anyMatch(role ->
                                role.getName() == RoleName.SERVICE_PROVIDER))
                .filter(profile -> profile.getCategories().stream()
                        .anyMatch(item -> item.getId().equals(category.getId())))
                .toList();
    }

    private boolean isEligibleStatus(AccountStatus status) {
        return status == AccountStatus.ACTIVE
                || status == AccountStatus.APPROVED;
    }
}
