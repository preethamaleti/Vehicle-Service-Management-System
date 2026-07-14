package com.system.vehicle.repository;

import com.system.vehicle.entity.BookingStatus;
import com.system.vehicle.entity.ServiceBooking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface ServiceBookingRepository extends JpaRepository<ServiceBooking, Long> {
    Page<ServiceBooking> findByCustomerId(Long customerId, Pageable pageable);
    Page<ServiceBooking> findByMechanicId(Long mechanicId, Pageable pageable);
    long countByStatus(BookingStatus status);
    long countByBookingDateBetween(LocalDateTime start, LocalDateTime end);
}
