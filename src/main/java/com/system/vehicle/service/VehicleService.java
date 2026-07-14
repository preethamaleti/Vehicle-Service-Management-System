package com.system.vehicle.service;

import com.system.vehicle.dto.VehicleRequestDto;
import com.system.vehicle.dto.VehicleResponseDto;
import com.system.vehicle.entity.Customer;
import com.system.vehicle.entity.Vehicle;
import com.system.vehicle.exception.DuplicateEmailException; // Using duplicate email or generic duplicate for values
import com.system.vehicle.exception.UnauthorizedAccessException;
import com.system.vehicle.exception.VehicleNotFoundException;
import com.system.vehicle.mapper.EntityMapper;
import com.system.vehicle.repository.CustomerRepository;
import com.system.vehicle.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;
    private final EntityMapper entityMapper;

    public VehicleService(VehicleRepository vehicleRepository, CustomerRepository customerRepository, EntityMapper entityMapper) {
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
        this.entityMapper = entityMapper;
    }

    @Transactional
    public VehicleResponseDto registerVehicle(VehicleRequestDto dto, String customerEmail) {
        Customer customer = customerRepository.findByUserEmail(customerEmail)
                .orElseThrow(() -> new UnauthorizedAccessException("Customer profile not found. Please complete profile registration first."));

        if (vehicleRepository.existsByRegistrationNo(dto.getRegistrationNo())) {
            throw new DuplicateEmailException("Vehicle registration number is already registered: " + dto.getRegistrationNo());
        }

        if (vehicleRepository.existsByVin(dto.getVin())) {
            throw new DuplicateEmailException("Vehicle VIN is already registered: " + dto.getVin());
        }

        Vehicle vehicle = Vehicle.builder()
                .customer(customer)
                .brand(dto.getBrand())
                .model(dto.getModel())
                .year(dto.getYear())
                .registrationNo(dto.getRegistrationNo())
                .fuelType(dto.getFuelType())
                .vin(dto.getVin())
                .build();

        Vehicle savedVehicle = vehicleRepository.save(vehicle);
        return entityMapper.toVehicleResponse(savedVehicle);
    }

    @Transactional(readOnly = true)
    public Page<VehicleResponseDto> getVehicles(String email, boolean isAdmin, Pageable pageable) {
        if (isAdmin) {
            return vehicleRepository.findAll(pageable).map(entityMapper::toVehicleResponse);
        } else {
            Customer customer = customerRepository.findByUserEmail(email)
                    .orElseThrow(() -> new UnauthorizedAccessException("Customer profile not found"));
            return vehicleRepository.findByCustomerId(customer.getId(), pageable).map(entityMapper::toVehicleResponse);
        }
    }

    @Transactional(readOnly = true)
    public VehicleResponseDto getVehicleById(Long id, String email, boolean isAdmin) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle not found with ID: " + id));

        if (!isAdmin && !vehicle.getCustomer().getUser().getEmail().equals(email)) {
            throw new UnauthorizedAccessException("You are not authorized to view this vehicle");
        }

        return entityMapper.toVehicleResponse(vehicle);
    }

    @Transactional
    public VehicleResponseDto updateVehicle(Long id, VehicleRequestDto dto, String email, boolean isAdmin) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle not found with ID: " + id));

        if (!isAdmin && !vehicle.getCustomer().getUser().getEmail().equals(email)) {
            throw new UnauthorizedAccessException("You are not authorized to edit this vehicle");
        }

        // Check uniqueness if registrationNo or vin changes
        if (!vehicle.getRegistrationNo().equals(dto.getRegistrationNo()) && 
                vehicleRepository.existsByRegistrationNo(dto.getRegistrationNo())) {
            throw new DuplicateEmailException("Vehicle registration number is already registered: " + dto.getRegistrationNo());
        }

        if (!vehicle.getVin().equals(dto.getVin()) && vehicleRepository.existsByVin(dto.getVin())) {
            throw new DuplicateEmailException("Vehicle VIN is already registered: " + dto.getVin());
        }

        vehicle.setBrand(dto.getBrand());
        vehicle.setModel(dto.getModel());
        vehicle.setYear(dto.getYear());
        vehicle.setRegistrationNo(dto.getRegistrationNo());
        vehicle.setFuelType(dto.getFuelType());
        vehicle.setVin(dto.getVin());

        Vehicle updatedVehicle = vehicleRepository.save(vehicle);
        return entityMapper.toVehicleResponse(updatedVehicle);
    }

    @Transactional
    public void deleteVehicle(Long id, String email, boolean isAdmin) {
        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle not found with ID: " + id));

        if (!isAdmin && !vehicle.getCustomer().getUser().getEmail().equals(email)) {
            throw new UnauthorizedAccessException("You are not authorized to delete this vehicle");
        }

        vehicleRepository.delete(vehicle);
    }
}
