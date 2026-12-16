
package com.backend.notification.controller;

import com.backend.notification.entity.Notification;
import com.backend.notification.service.NotificationService;
import com.backend.customer.Customer;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<Map<String, Object>> getNotifications(
            @AuthenticationPrincipal Customer customer) {
        Long customerId = customer.getId();

        return notificationService.getAll(customerId)
                .stream()
                .map(notificationService::toResponse)
                .toList();
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(
            @AuthenticationPrincipal Customer customer) {
        Long customerId = customer.getId();

        return Map.of(
                "count",
                notificationService.getUnreadCount(customerId));
    }

    @PatchMapping("/{id}/read")
    public Map<String, String> markRead(
            @PathVariable Long id,
            @AuthenticationPrincipal Customer customer) {
        notificationService.markRead(
                customer.getId(), id);

        return Map.of("message", "Notification marked as read");
    }

    @PatchMapping("/read-all")
    public Map<String, String> markAllRead(
            @AuthenticationPrincipal Customer customer) {
        notificationService.markAllRead(customer.getId());

        return Map.of("message", "All notifications marked as read");
    }
}
