package com.system.vehicle.service;

import com.system.vehicle.dto.VehicleRequestDto;
import com.system.vehicle.dto.VehicleResponseDto;
import com.system.vehicle.entity.Customer;
import com.system.vehicle.entity.User;
import com.system.vehicle.entity.Vehicle;
import com.system.vehicle.exception.DuplicateEmailException;
import com.system.vehicle.exception.UnauthorizedAccessException;
import com.system.vehicle.exception.VehicleNotFoundException;
import com.system.vehicle.mapper.EntityMapper;
import com.system.vehicle.repository.CustomerRepository;
import com.system.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private EntityMapper entityMapper;

    @InjectMocks
    private VehicleService vehicleService;

    private Customer customer;
    private VehicleRequestDto requestDto;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        User user = User.builder().id(1L).email("customer@example.com").name("Jane Doe").build();
        customer = Customer.builder().id(1L).user(user).phone("9876543210").address("456 Oak Rd").build();

        requestDto = new VehicleRequestDto();
        requestDto.setBrand("Toyota");
        requestDto.setModel("Corolla");
        requestDto.setYear(2021);
        requestDto.setRegistrationNo("KA01AB1234");
        requestDto.setFuelType("Petrol");
        requestDto.setVin("12345678901234567");

        vehicle = Vehicle.builder()
                .id(1L)
                .customer(customer)
                .brand("Toyota")
                .model("Corolla")
                .year(2021)
                .registrationNo("KA01AB1234")
                .fuelType("Petrol")
                .vin("12345678901234567")
                .build();
    }

    @Test
    void registerVehicle_Success() {
        when(customerRepository.findByUserEmail("customer@example.com")).thenReturn(Optional.of(customer));
        when(vehicleRepository.existsByRegistrationNo(requestDto.getRegistrationNo())).thenReturn(false);
        when(vehicleRepository.existsByVin(requestDto.getVin())).thenReturn(false);
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(vehicle);

        VehicleResponseDto responseDto = VehicleResponseDto.builder()
                .id(1L)
                .brand("Toyota")
                .model("Corolla")
                .registrationNo("KA01AB1234")
                .build();
        when(entityMapper.toVehicleResponse(any(Vehicle.class))).thenReturn(responseDto);

        VehicleResponseDto result = vehicleService.registerVehicle(requestDto, "customer@example.com");

        assertNotNull(result);
        assertEquals("KA01AB1234", result.getRegistrationNo());
        verify(vehicleRepository, times(1)).save(any(Vehicle.class));
    }

    @Test
    void registerVehicle_DuplicateRegNo_ThrowsException() {
        when(customerRepository.findByUserEmail("customer@example.com")).thenReturn(Optional.of(customer));
        when(vehicleRepository.existsByRegistrationNo(requestDto.getRegistrationNo())).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> vehicleService.registerVehicle(requestDto, "customer@example.com"));
        verify(vehicleRepository, never()).save(any(Vehicle.class));
    }

    @Test
    void getVehicleById_Owner_Success() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        
        VehicleResponseDto responseDto = VehicleResponseDto.builder().id(1L).brand("Toyota").build();
        when(entityMapper.toVehicleResponse(vehicle)).thenReturn(responseDto);

        VehicleResponseDto result = vehicleService.getVehicleById(1L, "customer@example.com", false);

        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    void getVehicleById_Unauthorised_ThrowsException() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));

        assertThrows(UnauthorizedAccessException.class, () -> vehicleService.getVehicleById(1L, "hacker@example.com", false));
    }

    @Test
    void deleteVehicle_Success() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));

        vehicleService.deleteVehicle(1L, "customer@example.com", false);

        verify(vehicleRepository, times(1)).delete(vehicle);
    }
}
