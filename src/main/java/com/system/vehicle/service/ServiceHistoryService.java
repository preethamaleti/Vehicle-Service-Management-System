package com.system.vehicle.service;

import com.system.vehicle.dto.ServiceHistoryResponseDto;
import com.system.vehicle.entity.Customer;
import com.system.vehicle.entity.Mechanic;
import com.system.vehicle.entity.Vehicle;
import com.system.vehicle.exception.UnauthorizedAccessException;
import com.system.vehicle.exception.VehicleNotFoundException;
import com.system.vehicle.mapper.EntityMapper;
import com.system.vehicle.repository.CustomerRepository;
import com.system.vehicle.repository.MechanicRepository;
import com.system.vehicle.repository.ServiceHistoryRepository;
import com.system.vehicle.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServiceHistoryService {

    private final ServiceHistoryRepository historyRepository;
    private final CustomerRepository customerRepository;
    private final MechanicRepository mechanicRepository;
    private final VehicleRepository vehicleRepository;
    private final EntityMapper entityMapper;

    public ServiceHistoryService(
            ServiceHistoryRepository historyRepository,
            CustomerRepository customerRepository,
            MechanicRepository mechanicRepository,
            VehicleRepository vehicleRepository,
            EntityMapper entityMapper) {
        this.historyRepository = historyRepository;
        this.customerRepository = customerRepository;
        this.mechanicRepository = mechanicRepository;
        this.vehicleRepository = vehicleRepository;
        this.entityMapper = entityMapper;
    }

    @Transactional(readOnly = true)
    public Page<ServiceHistoryResponseDto> getHistory(String email, String role, Pageable pageable) {
        if ("ROLE_ADMIN".equals(role)) {
            return historyRepository.findAll(pageable).map(entityMapper::toServiceHistoryResponse);
        } else if ("ROLE_CUSTOMER".equals(role)) {
            Customer customer = customerRepository.findByUserEmail(email)
                    .orElseThrow(() -> new UnauthorizedAccessException("Customer profile not found"));
            return historyRepository.findByBookingCustomerId(customer.getId(), pageable).map(entityMapper::toServiceHistoryResponse);
        } else if ("ROLE_MECHANIC".equals(role)) {
            // Mechanics see histories of bookings they completed/serviced
            Mechanic mechanic = mechanicRepository.findByUserEmail(email)
                    .orElseThrow(() -> new UnauthorizedAccessException("Mechanic profile not found"));
            return historyRepository.findByBookingMechanicId(mechanic.getId(), pageable).map(entityMapper::toServiceHistoryResponse);
        }
        throw new UnauthorizedAccessException("Unauthorized role: " + role);
    }

    @Transactional(readOnly = true)
    public Page<ServiceHistoryResponseDto> getHistoryByVehicle(Long vehicleId, String email, String role, Pageable pageable) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle not found with ID: " + vehicleId));

        if ("ROLE_CUSTOMER".equals(role)) {
            if (!vehicle.getCustomer().getUser().getEmail().equals(email)) {
                throw new UnauthorizedAccessException("You are not authorized to view the history of this vehicle");
            }
        } else if ("ROLE_MECHANIC".equals(role)) {
            // Mechanics can view service history of any vehicle scheduled for maintenance
            // We allow this so mechanics know the vehicle background
        } else if (!"ROLE_ADMIN".equals(role)) {
            throw new UnauthorizedAccessException("Access denied");
        }

        return historyRepository.findByBookingVehicleId(vehicleId, pageable).map(entityMapper::toServiceHistoryResponse);
    }
}
