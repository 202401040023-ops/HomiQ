package com.backend.auth;

import com.backend.customer.AccountStatus;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.customer.RoleName;
import com.backend.customer.RoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProviderLoginSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void activeProviderCanLoginWithCorrectPassword() throws Exception {
        String email = "active-provider-" + UUID.randomUUID()
                + "@example.test";
        String password = "Provider-" + UUID.randomUUID() + "-Aa1!";
        createAccount(
                email,
                password,
                true,
                AccountStatus.ACTIVE,
                RoleName.SERVICE_PROVIDER);

        mockMvc.perform(post("/api/v1/auth/provider/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk());
    }

    @Test
    void providerLoginRejectsIncorrectPassword() throws Exception {
        String email = "provider-password-" + UUID.randomUUID()
                + "@example.test";
        createAccount(
                email,
                "Provider-" + UUID.randomUUID() + "-Aa1!",
                true,
                AccountStatus.ACTIVE,
                RoleName.SERVICE_PROVIDER);

        mockMvc.perform(post("/api/v1/auth/provider/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"WrongPassword123!"}
                                """.formatted(email)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void providerLoginRejectsUnverifiedEmail() throws Exception {
        String email = "unverified-provider-" + UUID.randomUUID()
                + "@example.test";
        String password = "Provider-" + UUID.randomUUID() + "-Aa1!";
        createAccount(
                email,
                password,
                false,
                AccountStatus.ACTIVE,
                RoleName.SERVICE_PROVIDER);

        mockMvc.perform(post("/api/v1/auth/provider/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isForbidden());
    }

    @Test
    void providerLoginRejectsBlockedSuspendedAndRejectedAccounts()
            throws Exception {
        for (AccountStatus status : new AccountStatus[] {
                AccountStatus.BLOCKED,
                AccountStatus.SUSPENDED,
                AccountStatus.REJECTED
        }) {
            String email = "restricted-provider-" + UUID.randomUUID()
                    + "@example.test";
            String password = "Provider-" + UUID.randomUUID() + "-Aa1!";
            createAccount(
                    email,
                    password,
                    true,
                    status,
                    RoleName.SERVICE_PROVIDER);

            mockMvc.perform(post("/api/v1/auth/provider/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"%s","password":"%s"}
                                    """.formatted(email, password)))
                    .andExpect(status().isForbidden());
        }
    }

    private void createAccount(
            String email,
            String password,
            boolean emailVerified,
            AccountStatus status,
            RoleName roleName) {
        Customer customer = new Customer();
        customer.setName("Test Provider");
        customer.setEmail(email);
        customer.setPhone("5551234567");
        customer.setPassword(passwordEncoder.encode(password));
        customer.setEmailVerified(emailVerified);
        customer.setAccountStatus(status);
        customer.getRoles().add(
                roleRepository.findByName(roleName).orElseThrow());
        customerRepository.save(customer);
    }
}
