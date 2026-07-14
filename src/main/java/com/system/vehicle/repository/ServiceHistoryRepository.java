package com.system.vehicle.repository;

import com.system.vehicle.entity.ServiceHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ServiceHistoryRepository extends JpaRepository<ServiceHistory, Long> {
    Page<ServiceHistory> findByBookingCustomerId(Long customerId, Pageable pageable);
    Page<ServiceHistory> findByBookingVehicleId(Long vehicleId, Pageable pageable);
    Page<ServiceHistory> findByBookingMechanicId(Long mechanicId, Pageable pageable);
    List<ServiceHistory> findByBookingVehicleId(Long vehicleId);
}
