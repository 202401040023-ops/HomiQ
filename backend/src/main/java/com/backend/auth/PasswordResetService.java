package com.backend.auth;

import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class PasswordResetService {

    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final int RESEND_COOLDOWN_SECONDS = 60;
    private static final int MAX_ATTEMPTS = 5;

    private final PasswordResetOtpRepository resetOtpRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService(
            PasswordResetOtpRepository resetOtpRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender) {
        this.resetOtpRepository = resetOtpRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
    }

    private String generateOtp() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    @Transactional
    public void sendResetOtp(String suppliedEmail) {
        String email = suppliedEmail.trim().toLowerCase(Locale.ROOT);
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null) {
            return;
        }

        PasswordResetOtp pending = resetOtpRepository.findByEmail(email)
                .orElseGet(PasswordResetOtp::new);

        if (pending.getResendAvailableAt() != null
                && LocalDateTime.now().isBefore(pending.getResendAvailableAt())) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait before requesting another OTP");
        }

        String otp = generateOtp();
        pending.setEmail(email);
        pending.setOtpHash(passwordEncoder.encode(otp));
        pending.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        pending.setFailedAttempts(0);
        pending.setResendAvailableAt(
                LocalDateTime.now().plusSeconds(RESEND_COOLDOWN_SECONDS));
        resetOtpRepository.save(pending);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("HomiQ password reset code");
        message.setText("Your password reset code is " + otp
                + ". It expires in 10 minutes.");
        mailSender.send(message);
    }

    @Transactional
    public void resetPassword(String suppliedEmail, String suppliedOtp, String newPassword) {
        String email = suppliedEmail.trim().toLowerCase(Locale.ROOT);
        PasswordResetOtp pending = resetOtpRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No password reset request found"));

        if (LocalDateTime.now().isAfter(pending.getExpiresAt())) {
            resetOtpRepository.delete(pending);
            throw new ResponseStatusException(HttpStatus.GONE, "OTP has expired");
        }
        if (pending.getFailedAttempts() >= MAX_ATTEMPTS) {
            resetOtpRepository.delete(pending);
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many incorrect attempts");
        }
        if (!passwordEncoder.matches(suppliedOtp.trim(), pending.getOtpHash())) {
            int attempts = pending.getFailedAttempts() + 1;
            pending.setFailedAttempts(attempts);
            resetOtpRepository.save(pending);
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Incorrect OTP");
        }

        Customer customer = customerRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"));
        customer.setPassword(passwordEncoder.encode(newPassword));
        customerRepository.save(customer);
        resetOtpRepository.delete(pending);
    }

    @Transactional
    public void changePassword(Long customerId, String currentPassword, String newPassword) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"));
        if (!passwordEncoder.matches(currentPassword, customer.getPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Current password is incorrect");
        }
        customer.setPassword(passwordEncoder.encode(newPassword));
        customerRepository.save(customer);
    }
}
