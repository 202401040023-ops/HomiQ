package com.backend.admin;

import com.backend.customer.Customer;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "admin_invitations")
public class AdminInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inviter_id", nullable = false)
    private Customer inviter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accepted_customer_id")
    private Customer acceptedCustomer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AdminInvitationStatus status;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private LocalDateTime acceptedAt;

    private LocalDateTime cancelledAt;

    @Column(nullable = false)
    private int resendCount;

    @Column(length = 100)
    private String pendingName;

    @Column(length = 15)
    private String pendingPhone;

    @Column
    private String pendingPasswordHash;

    @Column
    private String verificationOtpHash;

    private LocalDateTime verificationExpiresAt;

    @Column(nullable = false)
    private int verificationFailedAttempts;

    @PrePersist
    public void beforeSave() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void beforeUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public Customer getInviter() { return inviter; }
    public void setInviter(Customer inviter) { this.inviter = inviter; }
    public Customer getAcceptedCustomer() { return acceptedCustomer; }
    public void setAcceptedCustomer(Customer acceptedCustomer) {
        this.acceptedCustomer = acceptedCustomer;
    }
    public AdminInvitationStatus getStatus() { return status; }
    public void setStatus(AdminInvitationStatus status) { this.status = status; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public LocalDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(LocalDateTime acceptedAt) {
        this.acceptedAt = acceptedAt;
    }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }
    public int getResendCount() { return resendCount; }
    public void setResendCount(int resendCount) {
        this.resendCount = resendCount;
    }
    public String getPendingName() { return pendingName; }
    public void setPendingName(String pendingName) {
        this.pendingName = pendingName;
    }
    public String getPendingPhone() { return pendingPhone; }
    public void setPendingPhone(String pendingPhone) {
        this.pendingPhone = pendingPhone;
    }
    public String getPendingPasswordHash() { return pendingPasswordHash; }
    public void setPendingPasswordHash(String pendingPasswordHash) {
        this.pendingPasswordHash = pendingPasswordHash;
    }
    public String getVerificationOtpHash() { return verificationOtpHash; }
    public void setVerificationOtpHash(String verificationOtpHash) {
        this.verificationOtpHash = verificationOtpHash;
    }
    public LocalDateTime getVerificationExpiresAt() {
        return verificationExpiresAt;
    }
    public void setVerificationExpiresAt(LocalDateTime verificationExpiresAt) {
        this.verificationExpiresAt = verificationExpiresAt;
    }
    public int getVerificationFailedAttempts() {
        return verificationFailedAttempts;
    }
    public void setVerificationFailedAttempts(int verificationFailedAttempts) {
        this.verificationFailedAttempts = verificationFailedAttempts;
    }
}
