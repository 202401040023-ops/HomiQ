
package com.backend.auth;

import com.backend.auth.dto.LoginRequest;
import com.backend.auth.dto.RegisterRequest;
import com.backend.auth.dto.AuthResponse;
import com.backend.auth.verification.EmailVerificationService;
import com.backend.customer.AccountStatus;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.customer.RoleName;
import com.backend.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerificationService;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshExpirationDays;

    public AuthService(
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            EmailVerificationService emailVerificationService,
            JwtService jwtService,
            RefreshTokenRepository refreshTokenRepository,
            @Value("${app.jwt.refresh-expiration-days:7}") long refreshExpirationDays) {

        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailVerificationService = emailVerificationService;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshExpirationDays = refreshExpirationDays;
    }

    public String register(RegisterRequest request) {
        return emailVerificationService.startRegistration(request);
    }

    public Customer verifyEmail(String email, String otp) {
        return emailVerificationService.verifyEmail(email, otp);
    }

    public void resendRegistrationOtp(String email) {
        emailVerificationService.resendOtp(email);
    }

    public Customer getCustomerById(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"
                ));
    }

    public Customer login(LoginRequest request) {

        String email = request.email().trim().toLowerCase();

        Customer customer = customerRepository
                .findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"
                ));

        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                customer.getPassword()
        );

        if (!passwordMatches) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        if (!customer.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Email verification is required");
        }
        if (customer.getAccountStatus() == AccountStatus.BLOCKED
                || customer.getAccountStatus() == AccountStatus.SUSPENDED
                || customer.getAccountStatus() == AccountStatus.REJECTED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This account is not currently allowed to log in");
        }

        return customer;
    }

    @Transactional
    public AuthResponse authenticate(LoginRequest request, RoleName requiredRole) {
        Customer customer = login(request);
        boolean hasRole = customer.getRoles().stream()
                .anyMatch(role -> role.getName() == requiredRole);
        if (!hasRole) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This account does not have the required role");
        }

        String refreshToken = jwtService.generateRefreshTokenValue().toString();
        RefreshToken stored = new RefreshToken();
        stored.setCustomer(customer);
        stored.setTokenHash(hashToken(refreshToken));
        stored.setExpiresAt(LocalDateTime.now().plusDays(refreshExpirationDays));
        refreshTokenRepository.save(stored);

        Set<String> roles = customer.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());

        return new AuthResponse(
                jwtService.generateAccessToken(customer),
                refreshToken,
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                roles,
                customer.getAccountStatus().name());
    }

    @Transactional
    public AuthResponse authenticateAdmin(LoginRequest request) {
        Customer customer = login(request);
        boolean hasAdminRole = customer.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.ADMIN);
        if (!hasAdminRole) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This account is not an administrator");
        }
        return createAuthResponse(customer);
    }

    @Transactional
    private AuthResponse createAuthResponse(Customer customer) {
        String refreshToken = jwtService.generateRefreshTokenValue().toString();
        RefreshToken stored = new RefreshToken();
        stored.setCustomer(customer);
        stored.setTokenHash(hashToken(refreshToken));
        stored.setExpiresAt(LocalDateTime.now().plusDays(refreshExpirationDays));
        refreshTokenRepository.save(stored);

        Set<String> roles = customer.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());
        return new AuthResponse(
                jwtService.generateAccessToken(customer),
                refreshToken,
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                roles,
                customer.getAccountStatus().name());
    }

    @Transactional
    public AuthResponse refresh(String refreshToken) {
        RefreshToken stored = refreshTokenRepository
                .findByTokenHash(hashToken(refreshToken))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid refresh token"));

        if (stored.isRevoked()
                || LocalDateTime.now().isAfter(stored.getExpiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token has expired");
        }

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        Customer customer = stored.getCustomer();
        String newRefreshToken = jwtService.generateRefreshTokenValue().toString();
        RefreshToken replacement = new RefreshToken();
        replacement.setCustomer(customer);
        replacement.setTokenHash(hashToken(newRefreshToken));
        replacement.setExpiresAt(LocalDateTime.now().plusDays(refreshExpirationDays));
        refreshTokenRepository.save(replacement);

        Set<String> roles = customer.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());

        return new AuthResponse(
                jwtService.generateAccessToken(customer),
                newRefreshToken,
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                roles,
                customer.getAccountStatus().name());
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByTokenHash(hashToken(refreshToken))
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                });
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

    public Customer updateProfile(
            Long customerId,
            String name,
            String phone) {

        Customer customer = getCustomerById(customerId);
        customer.setName(name.trim());
        customer.setPhone(phone.trim());

        return customerRepository.save(customer);
    }
}
