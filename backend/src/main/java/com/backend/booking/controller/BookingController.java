
package com.backend.booking.controller;

import com.backend.booking.dto.BookingResponse;
import com.backend.booking.dto.CreateBookingRequest;
import com.backend.booking.service.BookingService;
import com.backend.customer.Customer;
import com.backend.customer.AccountStatus;
import com.backend.customer.RoleName;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(
            @RequestBody CreateBookingRequest request,
            @AuthenticationPrincipal Customer customer) {

        BookingResponse response =
                bookingService.createBooking(request, customer);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<BookingResponse>> getAllBookings(
            @AuthenticationPrincipal Customer customer) {
        if (customer.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.SERVICE_PROVIDER)) {
            if (customer.getAccountStatus() != AccountStatus.APPROVED) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Provider account must be approved to access jobs");
            }
            return ResponseEntity.ok(
                    bookingService.getProviderBookings(customer.getId()));
        }
        if (customer.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.ADMIN)) {
            return ResponseEntity.ok(bookingService.getAllBookings());
        }
        return ResponseEntity.ok(
                bookingService.getCustomerBookings(customer.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBookingById(
            @PathVariable Long id,
            @AuthenticationPrincipal Customer customer) {

        boolean isProvider = customer.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.SERVICE_PROVIDER);
        if (isProvider && customer.getAccountStatus() != AccountStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Provider account must be approved to access jobs");
        }

        return ResponseEntity.ok(
                bookingService.getBookingById(id, customer)
        );
    }
}
