
package com.backend.notification.repository;

import com.backend.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findByCustomer_IdOrderByCreatedAtDesc(
            Long customerId);

    long countByCustomer_IdAndReadFalse(Long customerId);

    Optional<Notification> findByIdAndCustomer_Id(
            Long id, Long customerId);
}
