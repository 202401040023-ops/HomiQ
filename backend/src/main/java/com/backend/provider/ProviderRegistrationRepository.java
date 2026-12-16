package com.backend.provider;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProviderRegistrationRepository extends JpaRepository<ProviderRegistration, Long> {
    Optional<ProviderRegistration> findByEmail(String email);
    void deleteByEmail(String email);
}
