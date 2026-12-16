
package com.backend.booking.repository;
import java.util.List;
import com.backend.booking.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    java.util.List<Booking> findByCustomerId(Long customerId);
    java.util.List<Booking> findByProviderId(Long providerId);
    List<Booking> findByCustomer_Id(Long customerId);
}
