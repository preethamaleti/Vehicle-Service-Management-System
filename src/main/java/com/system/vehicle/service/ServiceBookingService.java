package com.system.vehicle.service;

import com.system.vehicle.dto.*;
import com.system.vehicle.entity.*;
import com.system.vehicle.exception.BookingNotFoundException;
import com.system.vehicle.exception.UnauthorizedAccessException;
import com.system.vehicle.exception.UserNotFoundException;
import com.system.vehicle.exception.VehicleNotFoundException;
import com.system.vehicle.mapper.EntityMapper;
import com.system.vehicle.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class ServiceBookingService {

    private final ServiceBookingRepository bookingRepository;
    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;
    private final MechanicRepository mechanicRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final ServiceHistoryRepository historyRepository;
    private final EntityMapper entityMapper;

    public ServiceBookingService(
            ServiceBookingRepository bookingRepository,
            VehicleRepository vehicleRepository,
            CustomerRepository customerRepository,
            MechanicRepository mechanicRepository,
            ServiceTypeRepository serviceTypeRepository,
            ServiceHistoryRepository historyRepository,
            EntityMapper entityMapper) {
        this.bookingRepository = bookingRepository;
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
        this.mechanicRepository = mechanicRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.historyRepository = historyRepository;
        this.entityMapper = entityMapper;
    }

    @Transactional
    public BookingResponseDto bookService(BookingRequestDto dto, String customerEmail) {
        Customer customer = customerRepository.findByUserEmail(customerEmail)
                .orElseThrow(() -> new UnauthorizedAccessException("Customer profile not found"));

        Vehicle vehicle = vehicleRepository.findById(dto.getVehicleId())
                .orElseThrow(() -> new VehicleNotFoundException("Vehicle not found with ID: " + dto.getVehicleId()));

        // Ensure the vehicle belongs to the logged-in customer
        if (!vehicle.getCustomer().getId().equals(customer.getId())) {
            throw new UnauthorizedAccessException("You can only book services for your own vehicles");
        }

        ServiceType serviceType = serviceTypeRepository.findById(dto.getServiceTypeId())
                .orElseThrow(() -> new VehicleNotFoundException("Service type not found with ID: " + dto.getServiceTypeId()));

        ServiceBooking booking = ServiceBooking.builder()
                .customer(customer)
                .vehicle(vehicle)
                .serviceType(serviceType)
                .bookingDate(dto.getBookingDate())
                .status(BookingStatus.PENDING)
                .build();

        ServiceBooking saved = bookingRepository.save(booking);
        return entityMapper.toBookingResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponseDto> getBookings(String email, String role, Pageable pageable) {
        if ("ROLE_ADMIN".equals(role)) {
            return bookingRepository.findAll(pageable).map(entityMapper::toBookingResponse);
        } else if ("ROLE_CUSTOMER".equals(role)) {
            Customer customer = customerRepository.findByUserEmail(email)
                    .orElseThrow(() -> new UnauthorizedAccessException("Customer profile not found"));
            return bookingRepository.findByCustomerId(customer.getId(), pageable).map(entityMapper::toBookingResponse);
        } else if ("ROLE_MECHANIC".equals(role)) {
            Mechanic mechanic = mechanicRepository.findByUserEmail(email)
                    .orElseThrow(() -> new UnauthorizedAccessException("Mechanic profile not found"));
            return bookingRepository.findByMechanicId(mechanic.getId(), pageable).map(entityMapper::toBookingResponse);
        }
        throw new UnauthorizedAccessException("Unauthorized role: " + role);
    }

    @Transactional(readOnly = true)
    public BookingResponseDto getBookingById(Long id, String email, String role) {
        ServiceBooking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new BookingNotFoundException("Service booking not found with ID: " + id));

        validateAccessToBooking(booking, email, role);

        return entityMapper.toBookingResponse(booking);
    }

    @Transactional
    public BookingResponseDto updateBooking(Long id, BookingUpdateDto dto, String email, String role) {
        ServiceBooking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new BookingNotFoundException("Service booking not found with ID: " + id));

        if ("ROLE_ADMIN".equals(role)) {
            // Admin can assign mechanic and update status
            if (dto.getMechanicId() != null) {
                Mechanic mechanic = mechanicRepository.findById(dto.getMechanicId())
                        .orElseThrow(() -> new UserNotFoundException("Mechanic not found with ID: " + dto.getMechanicId()));
                booking.setMechanic(mechanic);
                booking.setStatus(BookingStatus.CONFIRMED); // Auto-confirm on mechanic assignment if pending
            }
            if (dto.getStatus() != null) {
                booking.setStatus(BookingStatus.valueOf(dto.getStatus().toUpperCase()));
            }
        } else if ("ROLE_CUSTOMER".equals(role)) {
            // Customer can only cancel their own bookings and only if they are not in progress/completed
            if (!booking.getCustomer().getUser().getEmail().equals(email)) {
                throw new UnauthorizedAccessException("You are not authorized to edit this booking");
            }
            if (dto.getStatus() != null && "CANCELLED".equalsIgnoreCase(dto.getStatus())) {
                if (booking.getStatus() == BookingStatus.IN_PROGRESS || booking.getStatus() == BookingStatus.COMPLETED) {
                    throw new IllegalStateException("Cannot cancel service booking that is in progress or completed");
                }
                booking.setStatus(BookingStatus.CANCELLED);
            } else {
                throw new UnauthorizedAccessException("Customers can only cancel bookings");
            }
        } else if ("ROLE_MECHANIC".equals(role)) {
            // Mechanic can update status (e.g. IN_PROGRESS) for assigned bookings
            if (booking.getMechanic() == null || !booking.getMechanic().getUser().getEmail().equals(email)) {
                throw new UnauthorizedAccessException("You can only update status for bookings assigned to you");
            }
            if (dto.getStatus() != null) {
                BookingStatus newStatus = BookingStatus.valueOf(dto.getStatus().toUpperCase());
                if (newStatus == BookingStatus.COMPLETED) {
                    throw new IllegalArgumentException("To complete a service, please use the dedicated /complete endpoint to record service remarks and cost");
                }
                booking.setStatus(newStatus);
            }
        }

        ServiceBooking updated = bookingRepository.save(booking);
        return entityMapper.toBookingResponse(updated);
    }

    @Transactional
    public void cancelBooking(Long id, String email, String role) {
        ServiceBooking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new BookingNotFoundException("Service booking not found with ID: " + id));

        boolean isAdmin = "ROLE_ADMIN".equals(role);
        if (!isAdmin && !booking.getCustomer().getUser().getEmail().equals(email)) {
            throw new UnauthorizedAccessException("You are not authorized to cancel this booking");
        }

        if (booking.getStatus() == BookingStatus.IN_PROGRESS || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel service booking that is in progress or completed");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
    }

    @Transactional
    public ServiceHistoryResponseDto completeService(Long id, CompleteServiceRequestDto dto, String email, String role) {
        ServiceBooking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new BookingNotFoundException("Service booking not found with ID: " + id));

        // Validation: Mechanic or Admin
        if ("ROLE_MECHANIC".equals(role)) {
            if (booking.getMechanic() == null || !booking.getMechanic().getUser().getEmail().equals(email)) {
                throw new UnauthorizedAccessException("You can only complete bookings assigned to you");
            }
        } else if (!"ROLE_ADMIN".equals(role)) {
            throw new UnauthorizedAccessException("Only assigned mechanics or admins can complete a service");
        }

        if (booking.getStatus() == BookingStatus.COMPLETED) {
            throw new IllegalStateException("This booking is already completed");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Cannot complete a cancelled booking");
        }

        // Update booking status
        booking.setStatus(BookingStatus.COMPLETED);
        bookingRepository.save(booking);

        // Record history
        ServiceHistory history = ServiceHistory.builder()
                .booking(booking)
                .remarks(dto.getRemarks())
                .cost(dto.getCost())
                .completedDate(LocalDate.now())
                .build();

        ServiceHistory savedHistory = historyRepository.save(history);
        return entityMapper.toServiceHistoryResponse(savedHistory);
    }

    private void validateAccessToBooking(ServiceBooking booking, String email, String role) {
        if ("ROLE_ADMIN".equals(role)) {
            return;
        }
        if ("ROLE_CUSTOMER".equals(role)) {
            if (!booking.getCustomer().getUser().getEmail().equals(email)) {
                throw new UnauthorizedAccessException("You are not authorized to view this booking");
            }
            return;
        }
        if ("ROLE_MECHANIC".equals(role)) {
            if (booking.getMechanic() == null || !booking.getMechanic().getUser().getEmail().equals(email)) {
                throw new UnauthorizedAccessException("You are not authorized to view this booking");
            }
            return;
        }
        throw new UnauthorizedAccessException("Access denied");
    }
}
