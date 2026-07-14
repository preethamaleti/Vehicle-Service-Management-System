package com.system.vehicle.service;

import com.system.vehicle.dto.DashboardStatsDto;
import com.system.vehicle.entity.BookingStatus;
import com.system.vehicle.repository.CustomerRepository;
import com.system.vehicle.repository.ServiceBookingRepository;
import com.system.vehicle.repository.VehicleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
public class DashboardService {

    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceBookingRepository bookingRepository;

    public DashboardService(
            CustomerRepository customerRepository,
            VehicleRepository vehicleRepository,
            ServiceBookingRepository bookingRepository) {
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsDto getDashboardStats() {
        LocalDateTime startOfToday = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime endOfToday = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        long totalCustomers = customerRepository.count();
        long totalVehicles = vehicleRepository.count();
        long todaysServices = bookingRepository.countByBookingDateBetween(startOfToday, endOfToday);
        long pendingServices = bookingRepository.countByStatus(BookingStatus.PENDING) + 
                              bookingRepository.countByStatus(BookingStatus.CONFIRMED);
        long completedServices = bookingRepository.countByStatus(BookingStatus.COMPLETED);

        return DashboardStatsDto.builder()
                .totalCustomers(totalCustomers)
                .totalVehicles(totalVehicles)
                .todaysServices(todaysServices)
                .pendingServices(pendingServices)
                .completedServices(completedServices)
                .build();
    }
}
