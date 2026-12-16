
package com.backend.booking.dto;

import com.backend.booking.entity.Booking;
import java.time.LocalDateTime;

public class BookingResponse {

    private Long id;
    private Long serviceCategoryId;
    private String serviceName;
    private String customerName;
    private String customerPhone;
    private String address;
    private LocalDateTime scheduledAt;
    private String status;
    private LocalDateTime createdAt;
    private Long providerId;

    public BookingResponse(Booking booking) {
        this.id = booking.getId();
        this.serviceCategoryId = booking.getServiceCategory().getId();
        this.serviceName = booking.getServiceCategory().getName();
        this.customerName = booking.getCustomerName();
        this.customerPhone = booking.getCustomerPhone();
        this.address = booking.getAddress();
        this.scheduledAt = booking.getScheduledAt();
        this.status = booking.getStatus();
        this.createdAt = booking.getCreatedAt();
        this.providerId = booking.getProvider() == null
                ? null
                : booking.getProvider().getId();
    }

    public Long getId() { return id; }
    public Long getServiceCategoryId() { return serviceCategoryId; }
    public String getServiceName() { return serviceName; }
    public String getCustomerName() { return customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public String getAddress() { return address; }
    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getProviderId() { return providerId; }
}
