package com.backend.provider;

import com.backend.customer.Customer;
import com.backend.servicecategory.entity.ServiceCategory;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "provider_profiles")
public class ProviderProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "customer_id", nullable = false, unique = true)
    private Customer customer;

    @Column(nullable = false, length = 20)
    private String mobileNumber;

    @Column(nullable = false, length = 1000)
    private String skills;

    @Column(nullable = false)
    private int experienceYears;

    @Column(nullable = false, length = 500)
    private String address;

    @Column(length = 500)
    private String documentPath;

    @Column(nullable = false)
    private boolean availableForBookings = true;

    @ManyToMany
    @JoinTable(
            name = "provider_categories",
            joinColumns = @JoinColumn(name = "provider_profile_id"),
            inverseJoinColumns = @JoinColumn(name = "service_category_id"))
    private Set<ServiceCategory> categories = new HashSet<>();

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void beforeSave() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }
    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }
    public int getExperienceYears() { return experienceYears; }
    public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getDocumentPath() { return documentPath; }
    public void setDocumentPath(String documentPath) { this.documentPath = documentPath; }
    public boolean isAvailableForBookings() { return availableForBookings; }
    public void setAvailableForBookings(boolean availableForBookings) {
        this.availableForBookings = availableForBookings;
    }
    public Set<ServiceCategory> getCategories() { return categories; }
    public void setCategories(Set<ServiceCategory> categories) { this.categories = categories; }
}
