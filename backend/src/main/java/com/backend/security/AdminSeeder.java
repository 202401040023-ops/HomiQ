package com.backend.security;

import com.backend.customer.AccountStatus;
import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.customer.RoleName;
import com.backend.customer.RoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class AdminSeeder implements ApplicationRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(AdminSeeder.class);

    private final CustomerRepository customerRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminSeeder(
            CustomerRepository customerRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email:hargudesavitri@gmail.com}") String email,
            @Value("${app.admin.password:}") String password) {
        this.customerRepository = customerRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {
            logger.warn(
                    "Initial admin was not seeded because ADMIN_EMAIL or "
                            + "ADMIN_PASSWORD is not configured");
            return;
        }

        String normalizedEmail = email.trim().toLowerCase();
        var existing = customerRepository.findByEmail(normalizedEmail);
        if (existing.isPresent()) {
            Customer admin = existing.get();
            admin.setPassword(passwordEncoder.encode(password));
            admin.setEmailVerified(true);
            admin.setAccountStatus(AccountStatus.ACTIVE);
            if (admin.getRoles().stream()
                    .noneMatch(role -> role.getName() == RoleName.ADMIN)) {
                admin.getRoles().add(
                        roleRepository.findByName(RoleName.ADMIN)
                                .orElseThrow());
            }
            customerRepository.save(admin);
            logger.info(
                    "Configured existing account {} as the initial ADMIN "
                            + "without removing existing roles",
                    normalizedEmail);
            return;
        }

        Customer admin = new Customer();
        admin.setName("HomiQ Administrator");
        admin.setEmail(normalizedEmail);
        admin.setPhone("0000000000");
        admin.setPassword(passwordEncoder.encode(password));
        admin.setEmailVerified(true);
        admin.setAccountStatus(AccountStatus.ACTIVE);
        admin.getRoles().add(
                roleRepository.findByName(RoleName.ADMIN)
                        .orElseThrow());
        customerRepository.save(admin);
        logger.info("Seeded initial ADMIN account for {}", normalizedEmail);
    }
}
