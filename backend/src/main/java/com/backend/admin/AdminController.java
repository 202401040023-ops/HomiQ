package com.backend.admin;

import com.backend.admin.dto.InviteAdminRequest;
import com.backend.customer.AccountStatus;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.customer.RoleName;
import com.backend.booking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final CustomerRepository customerRepository;
    private final AuditLogRepository auditLogRepository;
    private final BookingService bookingService;
    private final AdminInvitationService invitationService;

    public AdminController(
            CustomerRepository customerRepository,
            AuditLogRepository auditLogRepository,
            BookingService bookingService,
            AdminInvitationService invitationService) {
        this.customerRepository = customerRepository;
        this.auditLogRepository = auditLogRepository;
        this.bookingService = bookingService;
        this.invitationService = invitationService;
    }

    @GetMapping("/customers")
    public List<Map<String, Object>> customers() {
        return customerRepository.findAll().stream()
                .filter(customer -> customer.getRoles().stream()
                        .anyMatch(role -> role.getName() == RoleName.CUSTOMER))
                .map(this::customerSummary)
                .toList();
    }

    @GetMapping("/providers")
    public List<Map<String, Object>> providers() {
        return customerRepository.findAll().stream()
                .filter(customer -> customer.getRoles().stream()
                        .anyMatch(role -> role.getName() == RoleName.SERVICE_PROVIDER))
                .map(this::customerSummary)
                .toList();
    }

    @PatchMapping("/customers/{id}/status")
    public ResponseEntity<?> setCustomerStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Customer actor) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));
        AccountStatus status;
        try {
            status = AccountStatus.valueOf(body.getOrDefault("status", "").toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid account status");
        }
        if (status != AccountStatus.ACTIVE && status != AccountStatus.BLOCKED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Use ACTIVE or BLOCKED for customers");
        }
        customer.setAccountStatus(status);
        customerRepository.save(customer);
        audit(actor, "CUSTOMER_STATUS_CHANGED",
                "customerId=" + id + ",status=" + status);
        return ResponseEntity.ok(customerSummary(customer));
    }

    @PatchMapping("/providers/{id}/status")
    public ResponseEntity<?> setProviderStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Customer actor) {
        Customer provider = customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Provider not found"));
        AccountStatus status;
        try {
            status = AccountStatus.valueOf(body.getOrDefault("status", "").toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid account status");
        }
        if (status != AccountStatus.APPROVED
                && status != AccountStatus.REJECTED
                && status != AccountStatus.SUSPENDED
                && status != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid provider status");
        }
        provider.setAccountStatus(status);
        customerRepository.save(provider);
        audit(actor, "PROVIDER_STATUS_CHANGED",
                "providerId=" + id + ",status=" + status);
        return ResponseEntity.ok(customerSummary(provider));
    }

    @PostMapping("/invitations")
    public ResponseEntity<?> inviteAdmin(
            @AuthenticationPrincipal Customer actor,
            @Valid @RequestBody InviteAdminRequest request) {
        Map<String, Object> invitation =
                invitationService.invite(request, actor);
        audit(actor, "ADMIN_INVITED",
                "email=" + invitation.get("email"));
        return ResponseEntity.status(HttpStatus.CREATED).body(invitation);
    }

    @GetMapping("/invitations")
    public List<Map<String, Object>> invitations() {
        return invitationService.invitations();
    }

    @PostMapping("/invitations/{id}/resend")
    public ResponseEntity<?> resendInvitation(
            @PathVariable Long id,
            @AuthenticationPrincipal Customer actor) {
        Map<String, Object> invitation =
                invitationService.resend(id, actor);
        audit(actor, "ADMIN_INVITATION_RESENT",
                "invitationId=" + id);
        return ResponseEntity.ok(invitation);
    }

    @PostMapping("/invitations/{id}/cancel")
    public ResponseEntity<?> cancelInvitation(
            @PathVariable Long id,
            @AuthenticationPrincipal Customer actor) {
        Map<String, Object> invitation =
                invitationService.cancel(id);
        audit(actor, "ADMIN_INVITATION_CANCELLED",
                "invitationId=" + id);
        return ResponseEntity.ok(invitation);
    }

    @GetMapping("/admins")
    public List<Map<String, Object>> admins() {
        return invitationService.admins();
    }

    @DeleteMapping("/admins/{id}")
    public ResponseEntity<?> revokeAdmin(
            @PathVariable Long id,
            @AuthenticationPrincipal Customer actor) {
        Map<String, Object> response =
                invitationService.revokeAdmin(id, actor);
        audit(actor, "ADMIN_ROLE_REVOKED",
                "adminId=" + id);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/bookings/{bookingId}/assign/{providerId}")
    public ResponseEntity<?> assignBooking(
            @PathVariable Long bookingId,
            @PathVariable Long providerId,
            @AuthenticationPrincipal Customer actor) {
        var response = bookingService.assignProvider(bookingId, providerId);
        audit(actor, "BOOKING_ASSIGNED",
                "bookingId=" + bookingId + ",providerId=" + providerId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/audit-logs")
    public List<AuditLog> auditLogs() {
        return auditLogRepository.findAll();
    }

    private Map<String, Object> customerSummary(Customer customer) {
        return Map.of(
                "id", customer.getId(),
                "name", customer.getName(),
                "email", customer.getEmail(),
                "status", customer.getAccountStatus().name(),
                "roles", customer.getRoles().stream()
                        .map(role -> role.getName().name())
                        .toList());
    }

    private void audit(Customer actor, String action, String details) {
        AuditLog log = new AuditLog();
        log.setActorId(actor.getId());
        log.setAction(action);
        log.setDetails(details);
        auditLogRepository.save(log);
    }
}
