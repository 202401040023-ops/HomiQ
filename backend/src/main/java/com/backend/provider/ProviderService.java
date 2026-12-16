package com.backend.provider;

import com.backend.customer.AccountStatus;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.customer.RoleName;
import com.backend.customer.RoleRepository;
import com.backend.auth.verification.DevelopmentOtpMode;
import com.backend.provider.dto.ProviderRegisterRequest;
import com.backend.servicecategory.entity.ServiceCategory;
import com.backend.servicecategory.repository.ServiceCategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class ProviderService {

    private static final Logger logger =
            LoggerFactory.getLogger(ProviderService.class);
    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 5;

    private final ProviderRegistrationRepository registrationRepository;
    private final ProviderProfileRepository profileRepository;
    private final CustomerRepository customerRepository;
    private final RoleRepository roleRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final DevelopmentOtpMode developmentOtpMode;
    private final SecureRandom secureRandom = new SecureRandom();

    public ProviderService(
            ProviderRegistrationRepository registrationRepository,
            ProviderProfileRepository profileRepository,
            CustomerRepository customerRepository,
            RoleRepository roleRepository,
            ServiceCategoryRepository categoryRepository,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender,
            DevelopmentOtpMode developmentOtpMode) {
        this.registrationRepository = registrationRepository;
        this.profileRepository = profileRepository;
        this.customerRepository = customerRepository;
        this.roleRepository = roleRepository;
        this.categoryRepository = categoryRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.developmentOtpMode = developmentOtpMode;
    }

    private String generateOtp() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    @Transactional
    public String register(ProviderRegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (customerRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email is already registered");
        }

        ProviderRegistration pending = registrationRepository.findByEmail(email)
                .orElseGet(ProviderRegistration::new);
        String otp = generateOtp();
        pending.setName(request.name().trim());
        pending.setEmail(email);
        pending.setPhone(request.phone().trim());
        pending.setPasswordHash(passwordEncoder.encode(request.password()));
        pending.setMobileNumber(request.mobileNumber().trim());
        pending.setSkills(request.skills().trim());
        pending.setExperienceYears(request.experienceYears());
        pending.setAddress(request.address().trim());
        pending.setCategoryIds(request.categoryIds() == null
                ? new HashSet<>()
                : new HashSet<>(request.categoryIds()));
        pending.setOtpHash(passwordEncoder.encode(otp));
        pending.setExpiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        pending.setFailedAttempts(0);
        registrationRepository.save(pending);

        if (developmentOtpMode.isEnabled()) {
            return otp;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("HomiQ service provider verification code");
        message.setText("Your verification code is " + otp
                + ". It expires in 10 minutes.");
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            logger.error("Failed to send provider registration verification email",
                    exception);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "We couldn't send the OTP. Please check the email service configuration.");
        }
        return null;
    }

    @Transactional
    public Customer verifyEmail(String suppliedEmail, String suppliedOtp,
                                Set<Long> categoryIds) {
        String email = suppliedEmail.trim().toLowerCase(Locale.ROOT);
        ProviderRegistration pending = registrationRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No pending provider registration found"));

        if (LocalDateTime.now().isAfter(pending.getExpiresAt())) {
            throw new ResponseStatusException(HttpStatus.GONE, "OTP has expired");
        }
        if (pending.getFailedAttempts() >= MAX_ATTEMPTS
                || !passwordEncoder.matches(suppliedOtp.trim(), pending.getOtpHash())) {
            int attempts = pending.getFailedAttempts() + 1;
            pending.setFailedAttempts(attempts);
            registrationRepository.save(pending);
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Incorrect or expired OTP");
        }

        Customer customer = new Customer();
        customer.setName(pending.getName());
        customer.setEmail(pending.getEmail());
        customer.setPhone(pending.getPhone());
        customer.setPassword(pending.getPasswordHash());
        customer.setEmailVerified(true);
        customer.setAccountStatus(AccountStatus.PENDING_APPROVAL);
        customer.getRoles().add(
                roleRepository.findByName(RoleName.SERVICE_PROVIDER).orElseThrow());
        customer = customerRepository.save(customer);

        ProviderProfile profile = new ProviderProfile();
        profile.setCustomer(customer);
        profile.setMobileNumber(pending.getMobileNumber());
        profile.setSkills(pending.getSkills());
        profile.setExperienceYears(pending.getExperienceYears());
        profile.setAddress(pending.getAddress());

        Set<ServiceCategory> categories = new HashSet<>();
        Set<Long> selectedCategoryIds =
                categoryIds == null || categoryIds.isEmpty()
                        ? pending.getCategoryIds()
                        : categoryIds;
        if (selectedCategoryIds != null) {
            for (Long categoryId : selectedCategoryIds) {
                categoryRepository.findById(categoryId).ifPresent(categories::add);
            }
        }
        profile.setCategories(categories);
        profileRepository.save(profile);
        registrationRepository.delete(pending);
        return customer;
    }

    @Transactional
    public void resendOtp(String suppliedEmail) {
        String email = suppliedEmail.trim().toLowerCase(Locale.ROOT);
        ProviderRegistration pending = registrationRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No pending provider registration found"));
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
                LocalDateTime.now().plusSeconds(60));
        registrationRepository.save(pending);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("HomiQ service provider verification code");
        message.setText("Your verification code is " + otp
                + ". It expires in 10 minutes.");
        mailSender.send(message);
    }

    @Transactional
    public ProviderProfile uploadDocument(
            Long customerId,
            MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Document is required");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Document must be 5 MB or smaller");
        }
        String originalName = file.getOriginalFilename();
        String lowerName = originalName == null
                ? ""
                : originalName.toLowerCase(Locale.ROOT);
        if (!lowerName.endsWith(".pdf")
                && !lowerName.endsWith(".jpg")
                && !lowerName.endsWith(".jpeg")
                && !lowerName.endsWith(".png")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only PDF, JPG, JPEG, and PNG documents are allowed");
        }

        try {
            Path uploadDirectory = Paths.get("uploads", "provider-documents");
            Files.createDirectories(uploadDirectory);
            String extension = lowerName.substring(lowerName.lastIndexOf('.'));
            Path destination = uploadDirectory.resolve(
                    customerId + "-" + UUID.randomUUID() + extension);
            Files.copy(file.getInputStream(), destination,
                    StandardCopyOption.REPLACE_EXISTING);

            ProviderProfile profile = getProfile(customerId);
            profile.setDocumentPath(destination.toString());
            return profileRepository.save(profile);
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store provider document");
        }
    }

    public ProviderProfile getProfile(Long customerId) {
        return profileRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Provider profile not found"));
    }

    @Transactional
    public ProviderProfile setAvailability(
            Customer provider,
            boolean availableForBookings) {
        if (provider.getAccountStatus() != AccountStatus.ACTIVE
                && provider.getAccountStatus() != AccountStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Provider account must be active or approved");
        }
        ProviderProfile profile = getProfile(provider.getId());
        profile.setAvailableForBookings(availableForBookings);
        return profileRepository.save(profile);
    }
}
