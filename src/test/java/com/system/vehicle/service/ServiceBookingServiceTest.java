package com.system.vehicle.service;

import com.system.vehicle.dto.*;
import com.system.vehicle.entity.*;
import com.system.vehicle.exception.BookingNotFoundException;
import com.system.vehicle.exception.UnauthorizedAccessException;
import com.system.vehicle.mapper.EntityMapper;
import com.system.vehicle.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ServiceBookingServiceTest {

    @Mock
    private ServiceBookingRepository bookingRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private MechanicRepository mechanicRepository;

    @Mock
    private ServiceTypeRepository serviceTypeRepository;

    @Mock
    private ServiceHistoryRepository historyRepository;

    @Mock
    private EntityMapper entityMapper;

    @InjectMocks
    private ServiceBookingService bookingService;

    private Customer customer;
    private Vehicle vehicle;
    private ServiceType serviceType;
    private ServiceBooking booking;
    private BookingRequestDto requestDto;

    @BeforeEach
    void setUp() {
        User user = User.builder().id(1L).email("customer@example.com").name("John Doe").build();
        customer = Customer.builder().id(1L).user(user).build();

        vehicle = Vehicle.builder().id(1L).customer(customer).brand("Ford").model("Focus").build();
        serviceType = ServiceType.builder().id(1L).name("Oil Change").price(100.0).build();

        booking = ServiceBooking.builder()
                .id(1L)
                .customer(customer)
                .vehicle(vehicle)
                .serviceType(serviceType)
                .bookingDate(LocalDateTime.now().plusDays(2))
                .status(BookingStatus.PENDING)
                .build();

        requestDto = new BookingRequestDto();
        requestDto.setVehicleId(1L);
        requestDto.setServiceTypeId(1L);
        requestDto.setBookingDate(LocalDateTime.now().plusDays(2));
    }

    @Test
    void bookService_Success() {
        when(customerRepository.findByUserEmail("customer@example.com")).thenReturn(Optional.of(customer));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(serviceTypeRepository.findById(1L)).thenReturn(Optional.of(serviceType));
        when(bookingRepository.save(any(ServiceBooking.class))).thenReturn(booking);

        BookingResponseDto responseDto = BookingResponseDto.builder().id(1L).status("PENDING").build();
        when(entityMapper.toBookingResponse(any(ServiceBooking.class))).thenReturn(responseDto);

        BookingResponseDto result = bookingService.bookService(requestDto, "customer@example.com");

        assertNotNull(result);
        assertEquals("PENDING", result.getStatus());
        verify(bookingRepository, times(1)).save(any(ServiceBooking.class));
    }

    @Test
    void cancelBooking_Success() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        bookingService.cancelBooking(1L, "customer@example.com", "ROLE_CUSTOMER");

        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        verify(bookingRepository, times(1)).save(booking);
    }

    @Test
    void cancelBooking_InProgress_ThrowsException() {
        booking.setStatus(BookingStatus.IN_PROGRESS);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThrows(IllegalStateException.class, () -> 
                bookingService.cancelBooking(1L, "customer@example.com", "ROLE_CUSTOMER"));
    }

    @Test
    void completeService_Success() {
        booking.setStatus(BookingStatus.IN_PROGRESS);
        User mechanicUser = User.builder().id(2L).email("mechanic@example.com").role(Role.MECHANIC).build();
        Mechanic mechanic = Mechanic.builder().id(1L).user(mechanicUser).build();
        booking.setMechanic(mechanic);

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        CompleteServiceRequestDto completeDto = new CompleteServiceRequestDto();
        completeDto.setRemarks("Changed engine oil and filter");
        completeDto.setCost(110.0);

        ServiceHistory history = ServiceHistory.builder()
                .id(1L)
                .booking(booking)
                .remarks("Changed engine oil and filter")
                .cost(110.0)
                .completedDate(LocalDate.now())
                .build();
        when(historyRepository.save(any(ServiceHistory.class))).thenReturn(history);

        ServiceHistoryResponseDto responseDto = ServiceHistoryResponseDto.builder()
                .id(1L)
                .remarks("Changed engine oil and filter")
                .cost(110.0)
                .build();
        when(entityMapper.toServiceHistoryResponse(any(ServiceHistory.class))).thenReturn(responseDto);

        ServiceHistoryResponseDto result = bookingService.completeService(1L, completeDto, "mechanic@example.com", "ROLE_MECHANIC");

        assertNotNull(result);
        assertEquals(BookingStatus.COMPLETED, booking.getStatus());
        assertEquals("Changed engine oil and filter", result.getRemarks());
        verify(historyRepository, times(1)).save(any(ServiceHistory.class));
    }
}
