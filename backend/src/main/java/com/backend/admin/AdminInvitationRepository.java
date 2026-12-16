package com.backend.admin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AdminInvitationRepository
        extends JpaRepository<AdminInvitation, Long> {

    Optional<AdminInvitation> findByTokenHash(String tokenHash);

    Optional<AdminInvitation> findFirstByEmailAndStatusOrderByCreatedAtDesc(
            String email,
            AdminInvitationStatus status);

    List<AdminInvitation> findAllByOrderByCreatedAtDesc();

    List<AdminInvitation> findByStatusOrderByCreatedAtDesc(
            AdminInvitationStatus status);
}
