
package com.backend.auth.verification;

import com.backend.auth.dto.RegisterRequest;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.customer.RoleName;
import com.backend.customer.RoleRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class EmailVerificationService {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailVerificationService.class);
    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;

    private final EmailVerificationRepository verificationRepository;
    private final CustomerRepository customerRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final EmailValidationClient emailValidationClient;
    private final DevelopmentOtpMode developmentOtpMode;

    private final SecureRandom secureRandom = new SecureRandom();

    public EmailVerificationService(
            EmailVerificationRepository verificationRepository,
            CustomerRepository customerRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender,
            EmailValidationClient emailValidationClient,
            DevelopmentOtpMode developmentOtpMode) {

        this.verificationRepository = verificationRepository;
        this.customerRepository = customerRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.emailValidationClient = emailValidationClient;
        this.developmentOtpMode = developmentOtpMode;
    }

    private String generateOtp() {
        int otpNumber = secureRandom.nextInt(1_000_000);
        return String.format("%06d", otpNumber);
    }

    @Transactional
    public String startRegistration(RegisterRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Step 1: Validate email before creating a pending registration.
        String emailStatus;

        try {
            emailStatus = emailValidationClient.validate(email);
        } catch (RestClientException exception) {
            // Do not incorrectly reject a potentially valid email
            // if the external validation provider is unavailable.
            emailStatus = "unknown";
        }

        // Reject addresses the provider explicitly marks invalid.
        if ("invalid".equalsIgnoreCase(emailStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This email address appears to be invalid. "
                            + "Please check it and try again."
            );
        }

        // Step 2: Check whether this email is already registered.
        if (customerRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        // Step 3: Reuse an existing pending registration to avoid a
        // delete-then-insert conflict on the unique email constraint.
        EmailVerification pending = verificationRepository
                .findByEmail(email)
                .orElseGet(EmailVerification::new);

        // Step 4: Generate a six-digit OTP.
        String otp = generateOtp();

        // Step 5: Prepare the pending registration.
        pending.setName(request.name().trim());
        pending.setEmail(email);
        pending.setPhone(request.phone().trim());

        pending.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        pending.setOtpHash(
                passwordEncoder.encode(otp)
        );

        pending.setExpiresAt(
                LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES)
        );

        pending.setFailedAttempts(0);
        pending.setResendAvailableAt(
                LocalDateTime.now().plusSeconds(RESEND_COOLDOWN_SECONDS));

        // Step 6: Save pending registration.
        verificationRepository.save(pending);

        if (developmentOtpMode.isEnabled()) {
            return otp;
        }

        // Step 7: Send OTP to the email address.
        try {
            SimpleMailMessage message = new SimpleMailMessage();

            message.setTo(email);
            message.setSubject(
                    "Your HomiQ email verification code"
            );

            message.setText(
                    "Hello " + request.name().trim() + ",\n\n"
                            + "Your HomiQ verification code is: "
                            + otp + "\n\n"
                            + "This code expires in 10 minutes.\n"
                            + "If you did not request this code, ignore this email."
            );

            mailSender.send(message);

        } catch (MailException exception) {

            logger.error(
                    "Failed to send registration verification email",
                    exception
            );
            verificationRepository.deleteByEmail(email);

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "We couldn't send the OTP. "
                            + "Please check your email address."
            );
        }
        return null;
    }

    @Transactional
    public void resendOtp(String suppliedEmail) {
        String email = suppliedEmail.trim().toLowerCase(Locale.ROOT);
        EmailVerification pending = verificationRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No pending registration found"));

        if (pending.getResendAvailableAt() != null
                && LocalDateTime.now().isBefore(pending.getResendAvailableAt())) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait before requesting another OTP");
        }

        String otp = generateOtp();
        pending.setOtpHash(passwordEncoder.encode(otp));
        pending.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        pending.setFailedAttempts(0);
        pending.setResendAvailableAt(
                LocalDateTime.now().plusSeconds(RESEND_COOLDOWN_SECONDS));
        verificationRepository.save(pending);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Your HomiQ email verification code");
        message.setText("Your HomiQ verification code is " + otp
                + ". It expires in 10 minutes.");
        mailSender.send(message);
    }

    @Transactional
    public Customer verifyEmail(
            String suppliedEmail,
            String suppliedOtp) {

        String email = suppliedEmail
                .trim()
                .toLowerCase(Locale.ROOT);

        // Step 1: Find the pending registration.
        EmailVerification pending = verificationRepository
                .findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No pending registration found. Please register again."
                ));

        // Step 2: Check whether the OTP has expired.
        if (LocalDateTime.now().isAfter(pending.getExpiresAt())) {

            verificationRepository.delete(pending);

            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "OTP has expired. Please register again."
            );
        }

        // Step 3: Check the maximum number of attempts.
        if (pending.getFailedAttempts() >= MAX_ATTEMPTS) {

            verificationRepository.delete(pending);

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many incorrect attempts. Please register again."
            );
        }

        // Step 4: Verify the supplied OTP.
        String normalizedOtp = suppliedOtp == null ? "" : suppliedOtp.trim();

        if (!passwordEncoder.matches(
                normalizedOtp,
                pending.getOtpHash())) {

            int attempts = pending.getFailedAttempts() + 1;

            if (attempts >= MAX_ATTEMPTS) {

                verificationRepository.delete(pending);

                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Too many incorrect attempts. Please register again."
                );
            }

            pending.setFailedAttempts(attempts);
            verificationRepository.save(pending);

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Incorrect OTP. Please try again."
            );
        }

        // Step 5: Check again before creating the customer.
        if (customerRepository.existsByEmail(email)) {

            verificationRepository.delete(pending);

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        // Step 6: Create the customer after successful OTP verification.
        Customer customer = new Customer();

        customer.setName(pending.getName());
        customer.setEmail(pending.getEmail());
        customer.setPhone(pending.getPhone());
        customer.setPassword(pending.getPasswordHash());
        customer.setEmailVerified(true);
        customer.setAccountStatus(com.backend.customer.AccountStatus.ACTIVE);
        customer.getRoles().add(
                roleRepository.findByName(RoleName.CUSTOMER)
                        .orElseThrow()
        );

        Customer savedCustomer = customerRepository.save(customer);

        // Step 7: Remove the pending registration.
        verificationRepository.delete(pending);

        return savedCustomer;
    }
}
