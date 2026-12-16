
package com.backend.booking.service;

import com.backend.booking.dto.BookingResponse;
import com.backend.booking.dto.CreateBookingRequest;
import com.backend.booking.entity.Booking;
import com.backend.booking.repository.BookingRepository;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.notification.service.NotificationService;
import com.backend.servicecategory.entity.ServiceCategory;
import com.backend.servicecategory.repository.ServiceCategoryRepository;
import com.backend.servicecategory.service.ServiceAvailabilityService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import com.backend.customer.AccountStatus;
import com.backend.customer.RoleName;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final CustomerRepository customerRepository;
    private final NotificationService notificationService;
    private final ServiceAvailabilityService availabilityService;

    public BookingService(
            BookingRepository bookingRepository,
            ServiceCategoryRepository categoryRepository,
            CustomerRepository customerRepository,
            NotificationService notificationService,
            ServiceAvailabilityService availabilityService) {

        this.bookingRepository = bookingRepository;
        this.categoryRepository = categoryRepository;
        this.customerRepository = customerRepository;
        this.notificationService = notificationService;
        this.availabilityService = availabilityService;
    }

    @Transactional
    public BookingResponse createBooking(
            CreateBookingRequest request,
            Customer customer) {

        if (request.getServiceCategoryId() == null
                || request.getCustomerName() == null
                || request.getCustomerName().isBlank()
                || request.getCustomerPhone() == null
                || request.getCustomerPhone().isBlank()
                || request.getAddress() == null
                || request.getAddress().isBlank()
                || request.getScheduledAt() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All booking fields are required");
        }

        if (request.getScheduledAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking date and time must be in the future");
        }

        ServiceCategory category = categoryRepository
                .findById(request.getServiceCategoryId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service category not found"));

        if (!category.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This service is not currently offered");
        }

        Customer provider = null;
        if (request.getProviderId() != null) {
            provider = customerRepository.findById(request.getProviderId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Selected provider not found"));
            if (!availabilityService.isEligibleProvider(provider, category)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The selected provider is not currently available "
                                + "for this service");
            }
        } else if (!availabilityService.hasAvailableProvider(category)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Sorry! No service provider is currently available "
                            + "for this service. Please try another service.");
        }

        Booking booking = new Booking();
        booking.setServiceCategory(category);
        booking.setCustomer(customer);
        booking.setCustomerName(request.getCustomerName().trim());
        booking.setCustomerPhone(request.getCustomerPhone().trim());
        booking.setAddress(request.getAddress().trim());
        booking.setScheduledAt(request.getScheduledAt());
        if (provider != null) {
            booking.setProvider(provider);
            booking.setStatus("ASSIGNED");
        } else {
            booking.setStatus("PENDING_ASSIGNMENT");
        }

        Booking saved = bookingRepository.save(booking);

        // Save a persistent notification for the logged-in customer.
        notificationService.create(
                customer.getId(),
                "Booking Received",
                "Your booking #" + saved.getId()
                        + " has been received. We will update you when its status changes.",
                "BOOKING_CREATED",
                true
        );

        return new BookingResponse(saved);
    }

    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAll()
                .stream()
                .map(BookingResponse::new)
                .toList();
    }

    public List<BookingResponse> getCustomerBookings(Long customerId) {
        return bookingRepository.findByCustomerId(customerId).stream()
                .map(BookingResponse::new)
                .toList();
    }

    public List<BookingResponse> getProviderBookings(Long providerId) {
        return bookingRepository.findByProviderId(providerId).stream()
                .map(BookingResponse::new)
                .toList();
    }

    public BookingResponse getBookingById(Long id, Customer actor) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found"));

        boolean isAdmin = actor.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.ADMIN);
        boolean isOwner = booking.getCustomer().getId().equals(actor.getId());
        boolean isAssignedProvider = booking.getProvider() != null
                && booking.getProvider().getId().equals(actor.getId());
        if (!isAdmin && !isOwner && !isAssignedProvider) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access this booking");
        }

        return new BookingResponse(booking);
    }

    @Transactional
    public BookingResponse assignProvider(Long bookingId, Long providerId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Booking not found"));
        Customer provider = customerRepository.findById(providerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Provider not found"));
        boolean isProvider = provider.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.SERVICE_PROVIDER);
        if (!isProvider
                || (provider.getAccountStatus() != AccountStatus.APPROVED
                        && provider.getAccountStatus() != AccountStatus.ACTIVE)
                || !availabilityService.isEligibleProvider(
                        provider, booking.getServiceCategory())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only eligible available providers can be assigned");
        }
        booking.setProvider(provider);
        booking.setStatus("ASSIGNED");
        return new BookingResponse(bookingRepository.save(booking));
    }

    @Transactional
    public BookingResponse updateProviderStatus(
            Long bookingId,
            Customer provider,
            String status) {
        if (provider.getAccountStatus() != AccountStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Provider account is not approved");
        }
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Booking not found"));
        if (booking.getProvider() == null
                || !booking.getProvider().getId().equals(provider.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Booking is not assigned to this provider");
        }
        if (!status.equals("ACCEPTED")
                && !status.equals("IN_PROGRESS")
                && !status.equals("COMPLETED")
                && !status.equals("CANCELLED")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid booking status");
        }
        booking.setStatus(status);
        return new BookingResponse(bookingRepository.save(booking));
    }
}
