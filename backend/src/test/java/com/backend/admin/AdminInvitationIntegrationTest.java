package com.backend.admin;

import com.backend.admin.dto.AcceptAdminInvitationRequest;
import com.backend.admin.dto.InviteAdminRequest;
import com.backend.admin.dto.VerifyAdminInvitationRequest;
import com.backend.auth.AuthService;
import com.backend.auth.dto.LoginRequest;
import com.backend.customer.AccountStatus;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.customer.RoleName;
import com.backend.customer.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.admin.email=initial-admin@example.test",
        "app.admin.password=${ADMIN_PASSWORD}",
        "app.auth.dev-otp.enabled=true"
})
@AutoConfigureMockMvc
@Transactional
class AdminInvitationIntegrationTest {

    private static final String INITIAL_ADMIN_EMAIL =
            "initial-admin@example.test";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AdminInvitationRepository invitationRepository;

    @Autowired
    private AdminInvitationService invitationService;

    @MockitoBean
    private AdminInvitationEmailService emailService;

    private String initialAdminAccessToken;

    @BeforeEach
    void setUp() {
        String initialAdminPassword = System.getenv("ADMIN_PASSWORD");
        assertTrue(initialAdminPassword != null
                && !initialAdminPassword.isBlank(),
                "ADMIN_PASSWORD must be set for this test");
        initialAdminAccessToken = authService.authenticateAdmin(
                new LoginRequest(
                        INITIAL_ADMIN_EMAIL,
                        initialAdminPassword)).accessToken();
    }

    @Test
    void invitationIsSingleUseAndCreatesANewAdmin() throws Exception {
        String email = "new-admin-" + UUID.randomUUID() + "@example.test";
        String newAdminPassword =
                "Admin-" + UUID.randomUUID() + "-Aa1!";

        mockMvc.perform(post("/api/v1/admin/invitations")
                        .header("Authorization",
                                "Bearer " + initialAdminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s"}
                                """.formatted(email)))
                .andExpect(status().isCreated());

        ArgumentCaptor<String> tokenCaptor =
                ArgumentCaptor.forClass(String.class);
        verify(emailService).sendInvitation(
                eq(email), tokenCaptor.capture());
        String token = tokenCaptor.getValue();

        mockMvc.perform(post("/api/v1/admin-invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","name":"New Admin",
                                 "phone":"5551234567","password":"%s"}
                                """.formatted(token, newAdminPassword)))
                .andExpect(status().isOk());

        ArgumentCaptor<String> otpCaptor =
                ArgumentCaptor.forClass(String.class);
        verify(emailService).sendInvitationOtp(
                eq(email), otpCaptor.capture());

        mockMvc.perform(post("/api/v1/admin-invitations/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","otp":"%s"}
                                """.formatted(token, otpCaptor.getValue())))
                .andExpect(status().isOk());

        Customer admin = customerRepository.findByEmail(email).orElseThrow();
        assertTrue(admin.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.ADMIN));
        assertFalse(admin.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.CUSTOMER));

        mockMvc.perform(post("/api/v1/admin-invitations/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","otp":"%s"}
                                """.formatted(token, otpCaptor.getValue())))
                .andExpect(status().isGone());

        var newAdminAuth = authService.authenticateAdmin(
                new LoginRequest(email, newAdminPassword));
        mockMvc.perform(post("/api/v1/admin/invitations")
                        .header("Authorization",
                                "Bearer " + newAdminAuth.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"another-admin@example.test"}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void unauthorizedInvitationApiIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/admin/invitations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"unauthorized@example.test"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedAdminCanAccessDashboardApi() throws Exception {
        mockMvc.perform(get("/api/v1/admin/admins")
                        .header("Authorization",
                                "Bearer " + initialAdminAccessToken))
                .andExpect(status().isOk());
    }

    @Test
    void expiredInvitationTokenIsRejected() {
        String email = "expired-" + UUID.randomUUID() + "@example.test";
        invitationService.invite(
                new InviteAdminRequest(email),
                customerRepository.findByEmail(INITIAL_ADMIN_EMAIL)
                        .orElseThrow());
        ArgumentCaptor<String> tokenCaptor =
                ArgumentCaptor.forClass(String.class);
        verify(emailService).sendInvitation(
                eq(email), tokenCaptor.capture());

        AdminInvitation invitation = invitationRepository.findAll().stream()
                .filter(item -> item.getEmail().equals(email))
                .findFirst()
                .orElseThrow();
        invitation.setExpiresAt(java.time.LocalDateTime.now().minusMinutes(1));
        invitationRepository.save(invitation);

        var exception = org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> invitationService.details(tokenCaptor.getValue()));
        assertEquals(org.springframework.http.HttpStatus.GONE,
                exception.getStatusCode());
    }

    @Test
    void existingCustomerIsPromotedWithoutDuplicateAccount() throws Exception {
        String email = "customer-" + UUID.randomUUID() + "@example.test";
        String customerPassword =
                "Customer-" + UUID.randomUUID() + "-Aa1!";
        Customer customer = new Customer();
        customer.setName("Existing Customer");
        customer.setEmail(email);
        customer.setPhone("5551234568");
        customer.setPassword(passwordEncoder.encode(customerPassword));
        customer.setEmailVerified(true);
        customer.setAccountStatus(AccountStatus.ACTIVE);
        customer.getRoles().add(
                roleRepository.findByName(RoleName.CUSTOMER).orElseThrow());
        customerRepository.save(customer);

        invitationService.invite(
                new InviteAdminRequest(email),
                customerRepository.findByEmail(INITIAL_ADMIN_EMAIL)
                        .orElseThrow());
        ArgumentCaptor<String> tokenCaptor =
                ArgumentCaptor.forClass(String.class);
        verify(emailService).sendInvitation(
                eq(email), tokenCaptor.capture());

        invitationService.accept(
                new AcceptAdminInvitationRequest(
                        tokenCaptor.getValue(), null, null, null));

        Customer promoted = customerRepository.findByEmail(email).orElseThrow();
        assertTrue(promoted.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.CUSTOMER));
        assertTrue(promoted.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.ADMIN));
        assertTrue(customerRepository.findAll().stream()
                .filter(item -> item.getEmail().equals(email))
                .count() == 1);
    }

    @Test
    void finalActiveAdminCannotBeRevoked() {
        Customer target = customerRepository.findByEmail(
                INITIAL_ADMIN_EMAIL).orElseThrow();
        customerRepository.findAll().stream()
                .filter(customer -> !customer.getId().equals(target.getId()))
                .filter(customer -> customer.getAccountStatus()
                        == AccountStatus.ACTIVE)
                .filter(customer -> customer.getRoles().stream()
                        .anyMatch(role -> role.getName() == RoleName.ADMIN))
                .forEach(customer -> {
                    customer.setAccountStatus(AccountStatus.BLOCKED);
                    customerRepository.save(customer);
                });
        Customer blockedAdmin = new Customer();
        String blockedPassword =
                "Blocked-" + UUID.randomUUID() + "-Aa1!";
        blockedAdmin.setName("Blocked Admin");
        blockedAdmin.setEmail("blocked-" + UUID.randomUUID()
                + "@example.test");
        blockedAdmin.setPhone("5551234569");
        blockedAdmin.setPassword(passwordEncoder.encode(blockedPassword));
        blockedAdmin.setEmailVerified(true);
        blockedAdmin.setAccountStatus(AccountStatus.BLOCKED);
        blockedAdmin.getRoles().add(
                roleRepository.findByName(RoleName.ADMIN).orElseThrow());
        customerRepository.save(blockedAdmin);

        org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> invitationService.revokeAdmin(
                        target.getId(), blockedAdmin));
    }

    @Test
    void publicAdminEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/admin/admins"))
                .andExpect(status().isUnauthorized());
    }
}
