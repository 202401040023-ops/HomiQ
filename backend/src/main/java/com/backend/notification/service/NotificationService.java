
package com.backend.notification.service;

import com.backend.customer.Customer;
import com.backend.customer.CustomerRepository;
import com.backend.notification.entity.Notification;
import com.backend.notification.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CustomerRepository customerRepository;
    private final EmailService emailService;

    public NotificationService(
            NotificationRepository notificationRepository,
            CustomerRepository customerRepository,
            EmailService emailService) {
        this.notificationRepository = notificationRepository;
        this.customerRepository = customerRepository;
        this.emailService = emailService;
    }

    @Transactional
    public Notification create(
            Long customerId,
            String title,
            String message,
            String type,
            boolean sendEmail) {

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));

        Notification notification = new Notification();
        notification.setCustomer(customer);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);

        Notification saved = notificationRepository.save(notification);

        // Email failure must not prevent the notification being stored.
        if (sendEmail) {
            try {
                emailService.sendNotification(
                        customer.getEmail(), title, message);
            } catch (Exception exception) {
                // Replace with a proper logger in production.
                System.err.println(
                        "Notification email failed: "
                                + exception.getMessage());
            }
        }

        return saved;
    }

    @Transactional(readOnly = true)
    public List<Notification> getAll(Long customerId) {
        return notificationRepository
                .findByCustomer_IdOrderByCreatedAtDesc(customerId);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long customerId) {
        return notificationRepository
                .countByCustomer_IdAndReadFalse(customerId);
    }

    @Transactional
    public void markRead(Long customerId, Long notificationId) {
        Notification notification = notificationRepository
                .findByIdAndCustomer_Id(notificationId, customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Notification not found"));

        notification.setRead(true);
    }

    @Transactional
    public void markAllRead(Long customerId) {
        List<Notification> notifications = getAll(customerId);
        notifications.forEach(n -> n.setRead(true));
    }

    public Map<String, Object> toResponse(Notification n) {
        return Map.of(
                "id", n.getId(),
                "title", n.getTitle(),
                "message", n.getMessage(),
                "type", n.getType(),
                "read", n.isRead(),
                "createdAt", n.getCreatedAt().toString()
        );
    }
}
