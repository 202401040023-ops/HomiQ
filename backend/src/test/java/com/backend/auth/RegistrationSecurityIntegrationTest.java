package com.backend.auth;

import com.backend.auth.verification.EmailValidationClient;
import com.backend.auth.verification.EmailVerificationRepository;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.provider.ProviderRegistrationRepository;
import com.backend.provider.ProviderProfileRepository;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.auth.dev-otp.enabled=true")
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class RegistrationSecurityIntegrationTest {

    private static final String PASSWORD = "TestOnlyPass123!";
    private static final Pattern DEVELOPMENT_OTP =
            Pattern.compile("\"developmentOtp\":\"(\\d{6})\"");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private EmailVerificationRepository emailVerificationRepository;

    @Autowired
    private ProviderRegistrationRepository providerRegistrationRepository;

    @Autowired
    private ProviderProfileRepository providerProfileRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private EmailValidationClient emailValidationClient;

    @BeforeEach
    void setUp() {
        when(emailValidationClient.validate(anyString())).thenReturn("valid");
    }

    @Test
    void customerRegistrationIsPublicAndCompletesWithDevelopmentOtp() throws Exception {
        String email = "customer-" + UUID.randomUUID() + "@example.test";
        String registrationResponse = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Customer Test","email":"%s",
                                 "phone":"5551234567","password":"%s"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String otp = extractDevelopmentOtp(registrationResponse);
        var pending = emailVerificationRepository.findByEmail(email).orElseThrow();
        assertTrue(passwordEncoder.matches(PASSWORD, pending.getPasswordHash()));
        assertTrue(passwordEncoder.matches(otp, pending.getOtpHash()));

        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","otp":"%s"}
                                """.formatted(email, otp)))
                .andExpect(status().isCreated());

        Customer customer = customerRepository.findByEmail(email).orElseThrow();
        assertTrue(customer.isEmailVerified());
        assertTrue(customer.getRoles().stream()
                .anyMatch(role -> role.getName().name().equals("CUSTOMER")));
        assertNotEquals(PASSWORD, customer.getPassword());
        assertTrue(passwordEncoder.matches(PASSWORD, customer.getPassword()));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void providerRegistrationIsPublicAndCreatesPendingProvider() throws Exception {
        String email = "provider-" + UUID.randomUUID() + "@example.test";
        String registrationResponse = mockMvc.perform(
                        post("/api/v1/auth/provider/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"name":"Provider Test","email":"%s",
                                         "phone":"5551234568","password":"%s",
                                         "mobileNumber":"5551234568",
                                         "skills":"Plumbing","experienceYears":2,
                                         "address":"Test address","categoryIds":[]}
                                        """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String otp = extractDevelopmentOtp(registrationResponse);
        var pending = providerRegistrationRepository.findByEmail(email).orElseThrow();
        assertTrue(passwordEncoder.matches(PASSWORD, pending.getPasswordHash()));
        assertTrue(passwordEncoder.matches(otp, pending.getOtpHash()));

        mockMvc.perform(post("/api/v1/auth/provider/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","otp":"%s"}
                                """.formatted(email, otp)))
                .andExpect(status().isCreated());

        Customer provider = customerRepository.findByEmail(email).orElseThrow();
        assertEquals("PENDING_APPROVAL", provider.getAccountStatus().name());
        assertTrue(provider.getRoles().stream()
                .anyMatch(role -> role.getName().name().equals("SERVICE_PROVIDER")));
        assertTrue(providerProfileRepository.findByCustomerId(provider.getId()).isPresent());

        mockMvc.perform(post("/api/v1/auth/provider/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void protectedCurrentUserEndpointStillRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void errorDispatchIsNotConvertedToUnauthorized() throws Exception {
        MockHttpServletRequestBuilder errorDispatch = get("/error")
                .with(request -> {
                    request.setDispatcherType(DispatcherType.ERROR);
                    request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 502);
                    request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI,
                            "/api/v1/auth/register");
                    return request;
                });

        mockMvc.perform(errorDispatch)
                .andExpect(status().isBadGateway());
    }

    private String extractDevelopmentOtp(String responseBody) {
        Matcher matcher = DEVELOPMENT_OTP.matcher(responseBody);
        assertTrue(matcher.find(), "Development response should include an OTP");
        return matcher.group(1);
    }
}
