package com.backend.provider;

import com.backend.auth.dto.OtpRequest;
import com.backend.customer.Customer;
import com.backend.provider.dto.ProviderRegisterRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import com.backend.booking.service.BookingService;
import com.backend.booking.dto.BookingResponse;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class ProviderController {

    private final ProviderService providerService;
    private final BookingService bookingService;

    public ProviderController(
            ProviderService providerService,
            BookingService bookingService) {
        this.providerService = providerService;
        this.bookingService = bookingService;
    }

    @PostMapping("/auth/provider/register")
    public ResponseEntity<?> register(@Valid @RequestBody ProviderRegisterRequest request) {
        String developmentOtp = providerService.register(request);
        Map<String, Object> response = new java.util.LinkedHashMap<>();
        response.put(
                "message",
                developmentOtp == null
                        ? "OTP sent to your email. Please verify your provider account."
                        : "Development OTP generated. Use it to verify your provider account.");
        response.put("email", request.email().trim());
        if (developmentOtp != null) {
            response.put("developmentOtp", developmentOtp);
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/auth/provider/resend-otp")
    public ResponseEntity<?> resendOtp(@RequestBody Map<String, String> body) {
        providerService.resendOtp(body.getOrDefault("email", ""));
        return ResponseEntity.ok(Map.of(
                "message", "A new OTP has been sent if a pending registration exists."));
    }

    @PostMapping("/auth/provider/verify-email")
    public ResponseEntity<?> verifyEmail(
            @RequestParam(required = false) String categoryIds,
            @Valid @RequestBody OtpRequest request) {
        java.util.Set<Long> ids = new java.util.HashSet<>();
        if (categoryIds != null && !categoryIds.isBlank()) {
            for (String value : categoryIds.split(",")) {
                try {
                    ids.add(Long.valueOf(value.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        Customer customer = providerService.verifyEmail(
                request.email(), request.otp(), ids);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Provider email verified. Account pending approval.",
                "id", customer.getId(),
                "status", customer.getAccountStatus().name()));
    }

    @PatchMapping("/providers/bookings/{bookingId}/status")
    public ResponseEntity<BookingResponse> updateBookingStatus(
            @PathVariable Long bookingId,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Customer provider) {
        String status = body.getOrDefault("status", "").toUpperCase();
        return ResponseEntity.ok(
                bookingService.updateProviderStatus(
                        bookingId, provider, status));
    }

    @PostMapping("/providers/document")
    public ResponseEntity<?> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal Customer provider) {
        ProviderProfile profile = providerService.uploadDocument(
                provider.getId(), file);
        return ResponseEntity.ok(Map.of(
                "message", "Document uploaded successfully",
                "documentUploaded", profile.getDocumentPath() != null));
    }

    @GetMapping("/providers/me")
    public ResponseEntity<?> profile(@AuthenticationPrincipal Customer customer) {
        ProviderProfile profile = providerService.getProfile(customer.getId());
        return ResponseEntity.ok(Map.of(
                "id", profile.getId(),
                "name", customer.getName(),
                "email", customer.getEmail(),
                "mobileNumber", profile.getMobileNumber(),
                "skills", profile.getSkills(),
                "experienceYears", profile.getExperienceYears(),
                "address", profile.getAddress(),
                "availableForBookings", profile.isAvailableForBookings(),
                "categories", profile.getCategories().stream()
                        .map(category -> Map.of(
                                "id", category.getId(),
                                "name", category.getName()))
                        .toList(),
                "status", customer.getAccountStatus().name()));
    }

    @PatchMapping("/providers/availability")
    public ResponseEntity<?> setAvailability(
            @RequestBody Map<String, Boolean> body,
            @AuthenticationPrincipal Customer provider) {
        Boolean availableForBookings =
                body.get("availableForBookings");
        if (availableForBookings == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "availableForBookings is required");
        }
        ProviderProfile profile = providerService.setAvailability(
                provider,
                availableForBookings);
        return ResponseEntity.ok(Map.of(
                "availableForBookings",
                profile.isAvailableForBookings()));
    }
}
