package com.backend.servicecategory;

import com.backend.booking.dto.CreateBookingRequest;
import com.backend.booking.service.BookingService;
import com.backend.customer.AccountStatus;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.customer.RoleName;
import com.backend.customer.RoleRepository;
import com.backend.provider.ProviderProfile;
import com.backend.provider.ProviderProfileRepository;
import com.backend.servicecategory.entity.ServiceCategory;
import com.backend.servicecategory.repository.ServiceCategoryRepository;
import com.backend.servicecategory.service.ServiceAvailabilityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ServiceAvailabilityIntegrationTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ServiceCategoryRepository categoryRepository;

    @Autowired
    private ProviderProfileRepository profileRepository;

    @Autowired
    private ServiceAvailabilityService availabilityService;

    @Autowired
    private BookingService bookingService;

    @Test
    void availableAndUnavailableServicesAreFilteredByEligibleProviders() {
        ServiceCategory availableCategory =
                createCategory("Available-" + UUID.randomUUID());
        ServiceCategory unavailableCategory =
                createCategory("Unavailable-" + UUID.randomUUID());
        Customer provider = createProvider(
                AccountStatus.APPROVED,
                true,
                availableCategory);

        var availableServices =
                availabilityService.getAvailableServices();
        assertTrue(availableServices.stream()
                .anyMatch(service ->
                        service.id().equals(availableCategory.getId())
                                && service.providerCount() == 1));
        assertTrue(availableServices.stream().noneMatch(
                service -> service.id().equals(unavailableCategory.getId())));

        var providers =
                availabilityService.getAvailableProviders(
                        availableCategory.getId());
        assertEquals(1, providers.size());
        assertEquals(provider.getId(), providers.get(0).id());

        ProviderProfile profile =
                profileRepository.findByCustomer(provider).orElseThrow();
        profile.setAvailableForBookings(false);
        profileRepository.save(profile);

        assertTrue(availabilityService.getAvailableServices().stream()
                .noneMatch(service ->
                        service.id().equals(availableCategory.getId())));
        assertTrue(availabilityService.getAvailableProviders(
                        availableCategory.getId()).isEmpty());
    }

    @Test
    void bookingBackendRejectsUnavailableProviderAndAcceptsEligibleProvider() {
        ServiceCategory category =
                createCategory("Booking-" + UUID.randomUUID());
        Customer customer = createCustomer();
        Customer provider = createProvider(
                AccountStatus.APPROVED,
                true,
                category);

        CreateBookingRequest request = createRequest(category, provider);
        var response = bookingService.createBooking(request, customer);
        assertEquals("ASSIGNED", response.getStatus());
        assertEquals(provider.getId(), response.getProviderId());

        ProviderProfile profile =
                profileRepository.findByCustomer(provider).orElseThrow();
        profile.setAvailableForBookings(false);
        profileRepository.save(profile);

        CreateBookingRequest unavailableRequest =
                createRequest(category, provider);
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.createBooking(
                        unavailableRequest, customer));
        assertEquals(409, exception.getStatusCode().value());
    }

    private CreateBookingRequest createRequest(
            ServiceCategory category,
            Customer provider) {
        CreateBookingRequest request = new CreateBookingRequest();
        request.setServiceCategoryId(category.getId());
        request.setProviderId(provider.getId());
        request.setCustomerName("Test Customer");
        request.setCustomerPhone("5551234567");
        request.setAddress("Test address");
        request.setScheduledAt(LocalDateTime.now().plusDays(1));
        return request;
    }

    private ServiceCategory createCategory(String name) {
        ServiceCategory category = new ServiceCategory();
        category.setName(name);
        category.setDescription("Test service");
        category.setActive(true);
        return categoryRepository.save(category);
    }

    private Customer createCustomer() {
        Customer customer = new Customer();
        customer.setName("Test Customer");
        customer.setEmail("customer-" + UUID.randomUUID() + "@example.test");
        customer.setPhone("5551234567");
        customer.setPassword(passwordEncoder.encode("CustomerPass123!"));
        customer.setEmailVerified(true);
        customer.setAccountStatus(AccountStatus.ACTIVE);
        customer.getRoles().add(
                roleRepository.findByName(RoleName.CUSTOMER).orElseThrow());
        return customerRepository.save(customer);
    }

    private Customer createProvider(
            AccountStatus status,
            boolean available,
            ServiceCategory category) {
        Customer provider = new Customer();
        provider.setName("Test Provider");
        provider.setEmail("provider-" + UUID.randomUUID() + "@example.test");
        provider.setPhone("5551234568");
        provider.setPassword(passwordEncoder.encode("ProviderPass123!"));
        provider.setEmailVerified(true);
        provider.setAccountStatus(status);
        provider.getRoles().add(
                roleRepository.findByName(RoleName.SERVICE_PROVIDER)
                        .orElseThrow());
        provider = customerRepository.save(provider);

        ProviderProfile profile = new ProviderProfile();
        profile.setCustomer(provider);
        profile.setMobileNumber("5551234568");
        profile.setSkills("Test skills");
        profile.setExperienceYears(3);
        profile.setAddress("Test provider address");
        profile.setAvailableForBookings(available);
        profile.setCategories(Set.of(category));
        profileRepository.save(profile);
        return provider;
    }
}
