package com.backend.auth;

import com.backend.auth.dto.AuthResponse;
import com.backend.auth.dto.EmailRequest;
import com.backend.auth.dto.LoginRequest;
import com.backend.auth.dto.RegisterRequest;
import com.backend.auth.dto.ResetPasswordRequest;
import com.backend.auth.verification.VerifyEmailRequest;
import com.backend.customer.Customer;
import com.backend.customer.RoleName;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    @Value("${app.auth.cookie.secure:false}")
    private boolean cookieSecure;

    @Value("${app.auth.cookie.same-site:Lax}")
    private String cookieSameSite;

    public AuthController(
            AuthService authService,
            PasswordResetService passwordResetService) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        String developmentOtp = authService.register(request);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put(
                "message",
                developmentOtp == null
                        ? "OTP sent to your email. Please verify to complete registration."
                        : "Development OTP generated. Use it to verify your email.");
        response.put("email", request.email().trim().toLowerCase(Locale.ROOT));
        if (developmentOtp != null) {
            response.put("developmentOtp", developmentOtp);
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify-email")
    public ResponseEntity<?> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        Customer customer = authService.verifyEmail(
                request.email().trim().toLowerCase(Locale.ROOT),
                request.otp().trim());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Email verified and registration successful",
                "id", customer.getId(),
                "name", customer.getName(),
                "email", customer.getEmail()));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<?> resendOtp(@Valid @RequestBody EmailRequest request) {
        authService.resendRegistrationOtp(request.email());
        return ResponseEntity.ok(Map.of(
                "message", "A new OTP has been sent if a pending registration exists."));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response) {
        AuthResponse auth = authService.authenticate(request, RoleName.CUSTOMER);
        addRefreshCookie(response, auth.refreshToken());
        return ResponseEntity.ok(auth);
    }

    @PostMapping("/provider/login")
    public ResponseEntity<AuthResponse> providerLogin(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response) {
        AuthResponse auth = authService.authenticate(request, RoleName.SERVICE_PROVIDER);
        addRefreshCookie(response, auth.refreshToken());
        return ResponseEntity.ok(auth);
    }

    @PostMapping("/admin/login")
    public ResponseEntity<AuthResponse> adminLogin(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response) {
        AuthResponse auth = authService.authenticateAdmin(request);
        addRefreshCookie(response, auth.refreshToken());
        return ResponseEntity.ok(auth);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            HttpServletRequest request,
            HttpServletResponse response) {
        String refreshToken = readRefreshCookie(request);
        if (refreshToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        AuthResponse auth = authService.refresh(refreshToken);
        addRefreshCookie(response, auth.refreshToken());
        return ResponseEntity.ok(auth);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            HttpServletRequest request,
            HttpServletResponse response) {
        String refreshToken = readRefreshCookie(request);
        if (refreshToken != null) {
            authService.logout(refreshToken);
        }
        addRefreshCookie(response, "");
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<?> currentCustomer(
            @AuthenticationPrincipal Customer customer) {
        return ResponseEntity.ok(Map.of(
                "id", customer.getId(),
                "name", customer.getName(),
                "email", customer.getEmail(),
                "phone", customer.getPhone(),
                "roles", customer.getRoles().stream()
                        .map(role -> role.getName().name())
                        .toList(),
                "accountStatus", customer.getAccountStatus().name()));
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(
            @AuthenticationPrincipal Customer customer,
            @RequestBody Map<String, String> body) {
        String name = body.get("name");
        String phone = body.get("phone");
        if (name == null || name.isBlank()
                || phone == null || phone.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Name and phone are required"));
        }
        Customer updated = authService.updateProfile(
                customer.getId(), name, phone);
        return ResponseEntity.ok(Map.of(
                "message", "Profile updated successfully",
                "id", updated.getId(),
                "name", updated.getName(),
                "email", updated.getEmail(),
                "phone", updated.getPhone()));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody EmailRequest request) {
        passwordResetService.sendResetOtp(request.email());
        return ResponseEntity.ok(Map.of(
                "message", "If the email is registered, a reset OTP has been sent."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(
                request.email(), request.otp(), request.newPassword());
        return ResponseEntity.ok(Map.of(
                "message", "Password reset successfully"));
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @AuthenticationPrincipal Customer customer,
            @RequestBody Map<String, String> body) {
        String currentPassword = body.get("currentPassword");
        String newPassword = body.get("newPassword");
        if (currentPassword == null || newPassword == null
                || newPassword.length() < 8 || newPassword.length() > 72) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid password values"));
        }
        passwordResetService.changePassword(
                customer.getId(), currentPassword, newPassword);
        return ResponseEntity.ok(Map.of(
                "message", "Password changed successfully"));
    }

    private void addRefreshCookie(HttpServletResponse response, String token) {
        int maxAge = token.isBlank() ? 0 : 7 * 24 * 60 * 60;
        response.setHeader("Set-Cookie",
                "refreshToken=" + token
                        + "; Path=/api/v1/auth"
                        + "; Max-Age=" + maxAge
                        + "; HttpOnly"
                        + (cookieSecure ? "; Secure" : "")
                        + "; SameSite=" + cookieSameSite);
    }

    private String readRefreshCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if ("refreshToken".equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
