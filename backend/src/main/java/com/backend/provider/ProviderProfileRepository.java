package com.backend.provider;

import com.backend.customer.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProviderProfileRepository extends JpaRepository<ProviderProfile, Long> {
    Optional<ProviderProfile> findByCustomer(Customer customer);
    Optional<ProviderProfile> findByCustomerId(Long customerId);
}
