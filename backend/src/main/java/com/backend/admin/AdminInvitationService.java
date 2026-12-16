package com.backend.admin;

import com.backend.admin.dto.AcceptAdminInvitationRequest;
import com.backend.admin.dto.InviteAdminRequest;
import com.backend.admin.dto.VerifyAdminInvitationRequest;
import com.backend.customer.AccountStatus;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.customer.RoleName;
import com.backend.customer.RoleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

@Service
public class AdminInvitationService {

    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final AdminInvitationRepository invitationRepository;
    private final CustomerRepository customerRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminInvitationEmailService emailService;
    private final long expirationHours;
    private final SecureRandom secureRandom = new SecureRandom();

    public AdminInvitationService(
            AdminInvitationRepository invitationRepository,
            CustomerRepository customerRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AdminInvitationEmailService emailService,
            @Value("${app.admin-invitation.expiration-hours:24}")
            long expirationHours) {
        this.invitationRepository = invitationRepository;
        this.customerRepository = customerRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.expirationHours = expirationHours;
    }

    @Transactional
    public Map<String, Object> invite(
            InviteAdminRequest request,
            Customer inviter) {
        String email = normalizeEmail(request.email());
        ensureAccountCanBeInvited(email);

        invitationRepository
                .findFirstByEmailAndStatusOrderByCreatedAtDesc(
                        email, AdminInvitationStatus.PENDING)
                .ifPresent(invitation -> {
                    if (LocalDateTime.now().isBefore(invitation.getExpiresAt())) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "A pending invitation already exists for this email");
                    }
                    invitation.setStatus(AdminInvitationStatus.EXPIRED);
                    invitationRepository.save(invitation);
                });

        String token = generateToken();
        AdminInvitation invitation = new AdminInvitation();
        invitation.setEmail(email);
        invitation.setInviter(inviter);
        invitation.setStatus(AdminInvitationStatus.PENDING);
        invitation.setTokenHash(hashToken(token));
        invitation.setExpiresAt(
                LocalDateTime.now().plusHours(expirationHours));
        invitation.setResendCount(0);
        invitationRepository.save(invitation);

        sendAndRecord(invitation, token);
        return invitationSummary(invitation);
    }

    @Transactional
    public Map<String, Object> resend(Long invitationId, Customer inviter) {
        AdminInvitation invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Invitation not found"));

        if (invitation.getStatus() == AdminInvitationStatus.PENDING
                && LocalDateTime.now().isBefore(invitation.getExpiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This invitation is still active");
        }
        if (invitation.getStatus() == AdminInvitationStatus.ACCEPTED
                || invitation.getStatus() == AdminInvitationStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This invitation cannot be resent");
        }

        ensureAccountCanBeInvited(invitation.getEmail());
        String token = generateToken();
        invitation.setStatus(AdminInvitationStatus.PENDING);
        invitation.setTokenHash(hashToken(token));
        invitation.setExpiresAt(
                LocalDateTime.now().plusHours(expirationHours));
        invitation.setResendCount(invitation.getResendCount() + 1);
        invitation.setVerificationOtpHash(null);
        invitation.setVerificationExpiresAt(null);
        invitation.setVerificationFailedAttempts(0);
        invitation.setPendingName(null);
        invitation.setPendingPhone(null);
        invitation.setPendingPasswordHash(null);
        invitationRepository.save(invitation);

        invitationRepository.save(invitation);
        sendAndRecord(invitation, token);
        return invitationSummary(invitation);
    }

    @Transactional
    public Map<String, Object> cancel(Long invitationId) {
        AdminInvitation invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Invitation not found"));
        if (invitation.getStatus() != AdminInvitationStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending invitations can be cancelled");
        }
        if (LocalDateTime.now().isAfter(invitation.getExpiresAt())) {
            invitation.setStatus(AdminInvitationStatus.EXPIRED);
            invitationRepository.save(invitation);
            throw new ResponseStatusException(
                    HttpStatus.GONE, "Invitation has expired");
        }
        invitation.setStatus(AdminInvitationStatus.CANCELLED);
        invitation.setCancelledAt(LocalDateTime.now());
        invitationRepository.save(invitation);
        return invitationSummary(invitation);
    }

    public Map<String, Object> details(String suppliedToken) {
        AdminInvitation invitation = validateToken(suppliedToken);
        var existing = customerRepository.findByEmail(invitation.getEmail());
        return Map.of(
                "email", invitation.getEmail(),
                "expiresAt", invitation.getExpiresAt().toString(),
                "existingAccount", existing.isPresent(),
                "emailVerified", existing.map(Customer::isEmailVerified)
                        .orElse(false));
    }

    @Transactional
    public Map<String, Object> accept(
            AcceptAdminInvitationRequest request) {
        AdminInvitation invitation = validateToken(request.token());
        var existing = customerRepository.findByEmail(invitation.getEmail());

        if (existing.isPresent()) {
            Customer customer = existing.get();
            ensureExistingAccountEligible(customer);
            if (customer.isEmailVerified()) {
                addAdminRole(customer);
                markAccepted(invitation, customer);
                return Map.of(
                        "message", "Admin invitation accepted",
                        "accepted", true);
            }
            sendOtp(invitation);
            return Map.of(
                    "message", "Verification OTP sent",
                    "accepted", false);
        }

        if (request.name() == null || request.name().isBlank()
                || request.phone() == null || request.phone().isBlank()
                || request.password() == null
                || request.password().length() < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Name, phone, and an 8-character password are required");
        }
        invitation.setPendingName(request.name().trim());
        invitation.setPendingPhone(request.phone().trim());
        invitation.setPendingPasswordHash(
                passwordEncoder.encode(request.password()));
        sendOtp(invitation);
        return Map.of(
                "message", "Verification OTP sent",
                "accepted", false);
    }

    @Transactional
    public Map<String, Object> verify(
            VerifyAdminInvitationRequest request) {
        AdminInvitation invitation = validateToken(request.token());
        if (invitation.getVerificationOtpHash() == null
                || invitation.getVerificationExpiresAt() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Request a verification OTP before accepting");
        }
        if (LocalDateTime.now().isAfter(
                invitation.getVerificationExpiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.GONE, "Verification OTP has expired");
        }
        if (invitation.getVerificationFailedAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many incorrect OTP attempts");
        }
        if (!passwordEncoder.matches(
                request.otp(), invitation.getVerificationOtpHash())) {
            invitation.setVerificationFailedAttempts(
                    invitation.getVerificationFailedAttempts() + 1);
            invitationRepository.save(invitation);
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Incorrect OTP");
        }

        var existing = customerRepository.findByEmail(invitation.getEmail());
        Customer customer;
        if (existing.isPresent()) {
            customer = existing.get();
            ensureExistingAccountEligible(customer);
            customer.setEmailVerified(true);
            addAdminRole(customer);
            customerRepository.save(customer);
        } else {
            customer = new Customer();
            customer.setName(invitation.getPendingName());
            customer.setEmail(invitation.getEmail());
            customer.setPhone(invitation.getPendingPhone());
            customer.setPassword(invitation.getPendingPasswordHash());
            customer.setEmailVerified(true);
            customer.setAccountStatus(AccountStatus.ACTIVE);
            customer.getRoles().add(
                    roleRepository.findByName(RoleName.ADMIN)
                            .orElseThrow());
            customer = customerRepository.save(customer);
        }
        markAccepted(invitation, customer);
        return Map.of(
                "message", "Admin invitation accepted",
                "accepted", true,
                "email", customer.getEmail());
    }

    public java.util.List<Map<String, Object>> invitations() {
        return invitationRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::invitationSummary)
                .toList();
    }

    public java.util.List<Map<String, Object>> admins() {
        return customerRepository.findAll().stream()
                .filter(customer -> hasRole(customer, RoleName.ADMIN))
                .map(customer -> Map.of(
                        "id", customer.getId(),
                        "name", customer.getName(),
                        "email", customer.getEmail(),
                        "status", customer.getAccountStatus().name(),
                        "roles", customer.getRoles().stream()
                                .map(role -> role.getName().name())
                                .toList()))
                .toList();
    }

    @Transactional
    public Map<String, Object> revokeAdmin(
            Long targetId,
            Customer actor) {
        if (targetId.equals(actor.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot revoke your own ADMIN role");
        }
        Customer target = customerRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Admin account not found"));
        if (!hasRole(target, RoleName.ADMIN)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This account is not an administrator");
        }

        long activeAdminCount = customerRepository.findAll().stream()
                .filter(customer -> customer.getAccountStatus()
                        == AccountStatus.ACTIVE)
                .filter(customer -> hasRole(customer, RoleName.ADMIN))
                .count();
        if (target.getAccountStatus() == AccountStatus.ACTIVE
                && activeAdminCount <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The final active administrator cannot be revoked");
        }

        target.getRoles().removeIf(
                role -> role.getName() == RoleName.ADMIN);
        customerRepository.save(target);
        return Map.of(
                "id", target.getId(),
                "email", target.getEmail(),
                "message", "ADMIN role revoked");
    }

    private void ensureAccountCanBeInvited(String email) {
        customerRepository.findByEmail(email).ifPresent(customer -> {
            if (hasRole(customer, RoleName.ADMIN)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This account is already an administrator");
            }
            ensureExistingAccountEligible(customer);
        });
    }

    private void ensureExistingAccountEligible(Customer customer) {
        if (customer.getAccountStatus() != AccountStatus.ACTIVE
                && customer.getAccountStatus() != AccountStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The existing account is not eligible for admin access");
        }
    }

    private AdminInvitation validateToken(String suppliedToken) {
        if (suppliedToken == null || suppliedToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invitation token is required");
        }
        AdminInvitation invitation = invitationRepository
                .findByTokenHash(hashToken(suppliedToken))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Invalid invitation token"));
        if (invitation.getStatus() != AdminInvitationStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.GONE, "Invitation token has already been used");
        }
        if (LocalDateTime.now().isAfter(invitation.getExpiresAt())) {
            invitation.setStatus(AdminInvitationStatus.EXPIRED);
            invitationRepository.save(invitation);
            throw new ResponseStatusException(
                    HttpStatus.GONE, "Invitation has expired");
        }
        return invitation;
    }

    private void sendOtp(AdminInvitation invitation) {
        String otp = String.format(
                "%06d", secureRandom.nextInt(1_000_000));
        invitation.setVerificationOtpHash(passwordEncoder.encode(otp));
        invitation.setVerificationExpiresAt(
                LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        invitation.setVerificationFailedAttempts(0);
        invitationRepository.save(invitation);
        try {
            emailService.sendInvitationOtp(invitation.getEmail(), otp);
        } catch (MailException | IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to send verification OTP");
        }
    }

    private void addAdminRole(Customer customer) {
        if (hasRole(customer, RoleName.ADMIN)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This account is already an administrator");
        }
        customer.getRoles().add(
                roleRepository.findByName(RoleName.ADMIN)
                        .orElseThrow());
        customerRepository.save(customer);
    }

    private boolean hasRole(Customer customer, RoleName roleName) {
        return customer.getRoles().stream()
                .anyMatch(role -> role.getName() == roleName);
    }

    private void markAccepted(
            AdminInvitation invitation,
            Customer acceptedCustomer) {
        invitation.setStatus(AdminInvitationStatus.ACCEPTED);
        invitation.setAcceptedAt(LocalDateTime.now());
        invitation.setAcceptedCustomer(acceptedCustomer);
        invitation.setVerificationOtpHash(null);
        invitationRepository.save(invitation);
    }

    private void sendAndRecord(
            AdminInvitation invitation,
            String token) {
        try {
            emailService.sendInvitation(invitation.getEmail(), token);
        } catch (MailException | IllegalStateException exception) {
            invitation.setStatus(AdminInvitationStatus.FAILED);
            invitationRepository.save(invitation);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to send admin invitation email");
        }
    }

    private Map<String, Object> invitationSummary(
            AdminInvitation invitation) {
        return Map.of(
                "id", invitation.getId(),
                "email", invitation.getEmail(),
                "status", invitation.getStatus().name(),
                "inviterEmail", invitation.getInviter().getEmail(),
                "inviterName", invitation.getInviter().getName(),
                "createdAt", invitation.getCreatedAt().toString(),
                "updatedAt", invitation.getUpdatedAt().toString(),
                "expiresAt", invitation.getExpiresAt().toString(),
                "resendCount", invitation.getResendCount());
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
