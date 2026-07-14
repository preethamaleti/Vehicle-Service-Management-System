package com.system.vehicle.mapper;

import com.system.vehicle.dto.*;
import com.system.vehicle.entity.*;
import org.springframework.stereotype.Component;

@Component
public class EntityMapper {

    public CustomerResponseDto toCustomerResponse(Customer customer) {
        if (customer == null) return null;
        return CustomerResponseDto.builder()
                .id(customer.getId())
                .userId(customer.getUser() != null ? customer.getUser().getId() : null)
                .name(customer.getUser() != null ? customer.getUser().getName() : null)
                .email(customer.getUser() != null ? customer.getUser().getEmail() : null)
                .phone(customer.getPhone())
                .address(customer.getAddress())
                .build();
    }

    public MechanicResponseDto toMechanicResponse(Mechanic mechanic) {
        if (mechanic == null) return null;
        return MechanicResponseDto.builder()
                .id(mechanic.getId())
                .userId(mechanic.getUser() != null ? mechanic.getUser().getId() : null)
                .name(mechanic.getUser() != null ? mechanic.getUser().getName() : null)
                .email(mechanic.getUser() != null ? mechanic.getUser().getEmail() : null)
                .specialization(mechanic.getSpecialization())
                .experience(mechanic.getExperience())
                .build();
    }

    public VehicleResponseDto toVehicleResponse(Vehicle vehicle) {
        if (vehicle == null) return null;
        return VehicleResponseDto.builder()
                .id(vehicle.getId())
                .customerId(vehicle.getCustomer() != null ? vehicle.getCustomer().getId() : null)
                .customerName(vehicle.getCustomer() != null && vehicle.getCustomer().getUser() != null ? 
                        vehicle.getCustomer().getUser().getName() : null)
                .brand(vehicle.getBrand())
                .model(vehicle.getModel())
                .year(vehicle.getYear())
                .registrationNo(vehicle.getRegistrationNo())
                .fuelType(vehicle.getFuelType())
                .vin(vehicle.getVin())
                .build();
    }

    public BookingResponseDto toBookingResponse(ServiceBooking booking) {
        if (booking == null) return null;
        return BookingResponseDto.builder()
                .id(booking.getId())
                .vehicleId(booking.getVehicle() != null ? booking.getVehicle().getId() : null)
                .vehicleName(booking.getVehicle() != null ? 
                        booking.getVehicle().getBrand() + " " + booking.getVehicle().getModel() : null)
                .registrationNo(booking.getVehicle() != null ? booking.getVehicle().getRegistrationNo() : null)
                .customerId(booking.getCustomer() != null ? booking.getCustomer().getId() : null)
                .customerName(booking.getCustomer() != null && booking.getCustomer().getUser() != null ? 
                        booking.getCustomer().getUser().getName() : null)
                .mechanicId(booking.getMechanic() != null ? booking.getMechanic().getId() : null)
                .mechanicName(booking.getMechanic() != null && booking.getMechanic().getUser() != null ? 
                        booking.getMechanic().getUser().getName() : null)
                .serviceTypeId(booking.getServiceType() != null ? booking.getServiceType().getId() : null)
                .serviceTypeName(booking.getServiceType() != null ? booking.getServiceType().getName() : null)
                .bookingDate(booking.getBookingDate())
                .status(booking.getStatus() != null ? booking.getStatus().name() : null)
                .build();
    }

    public ServiceHistoryResponseDto toServiceHistoryResponse(ServiceHistory history) {
        if (history == null) return null;
        ServiceBooking booking = history.getBooking();
        return ServiceHistoryResponseDto.builder()
                .id(history.getId())
                .bookingId(booking != null ? booking.getId() : null)
                .vehicleId(booking != null && booking.getVehicle() != null ? booking.getVehicle().getId() : null)
                .vehicleName(booking != null && booking.getVehicle() != null ? 
                        booking.getVehicle().getBrand() + " " + booking.getVehicle().getModel() : null)
                .registrationNo(booking != null && booking.getVehicle() != null ? 
                        booking.getVehicle().getRegistrationNo() : null)
                .customerName(booking != null && booking.getCustomer() != null && booking.getCustomer().getUser() != null ? 
                        booking.getCustomer().getUser().getName() : null)
                .mechanicName(booking != null && booking.getMechanic() != null && booking.getMechanic().getUser() != null ? 
                        booking.getMechanic().getUser().getName() : null)
                .serviceTypeName(booking != null && booking.getServiceType() != null ? booking.getServiceType().getName() : null)
                .remarks(history.getRemarks())
                .cost(history.getCost())
                .completedDate(history.getCompletedDate())
                .build();
    }

    public ServiceTypeDto toServiceTypeDto(ServiceType type) {
        if (type == null) return null;
        return ServiceTypeDto.builder()
                .id(type.getId())
                .name(type.getName())
                .description(type.getDescription())
                .price(type.getPrice())
                .build();
    }

    public ServiceCenterDto toServiceCenterDto(ServiceCenter center) {
        if (center == null) return null;
        return ServiceCenterDto.builder()
                .id(center.getId())
                .name(center.getName())
                .address(center.getAddress())
                .phone(center.getPhone())
                .build();
    }
}
