package com.system.vehicle.controller;

import com.system.vehicle.dto.*;
import com.system.vehicle.service.ServiceBookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/services")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Service Booking Module", description = "Endpoints for booking services, assigning mechanics, changing statuses, and completing maintenance tasks.")
public class ServiceBookingController {

    private final ServiceBookingService bookingService;

    public ServiceBookingController(ServiceBookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/book")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Schedule a service booking", description = "Allows a customer to schedule a service slot for one of their registered vehicles.")
    public ResponseEntity<BookingResponseDto> bookService(
            @Valid @RequestBody BookingRequestDto request,
            Authentication authentication) {
        String email = authentication.getName();
        BookingResponseDto booking = bookingService.bookService(request, email);
        return new ResponseEntity<>(booking, HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get list of service bookings", description = "Lists service bookings. Admins see all bookings. Customers see their own bookings. Mechanics see their assigned bookings.")
    public ResponseEntity<Page<BookingResponseDto>> getBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "bookingDate,desc") String sort,
            Authentication authentication) {

        String email = authentication.getName();
        String role = authentication.getAuthorities().iterator().next().getAuthority();

        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams[1].equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));

        return ResponseEntity.ok(bookingService.getBookings(email, role, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get booking details by ID", description = "Retrieves details of a service booking. Access is restricted to owner customer, assigned mechanic, or admin.")
    public ResponseEntity<BookingResponseDto> getBookingById(
            @PathVariable Long id,
            Authentication authentication) {
        String email = authentication.getName();
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        return ResponseEntity.ok(bookingService.getBookingById(id, email, role));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Update booking status or mechanic", description = "Allows updating booking details. Admins can assign mechanics and change status. Mechanics can start progress. Customers can cancel bookings.")
    public ResponseEntity<BookingResponseDto> updateBooking(
            @PathVariable Long id,
            @RequestBody BookingUpdateDto request,
            Authentication authentication) {
        String email = authentication.getName();
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        return ResponseEntity.ok(bookingService.updateBooking(id, request, email, role));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    @Operation(summary = "Cancel booking", description = "Cancels a service booking slot. Only allowed if status is PENDING or CONFIRMED.")
    public ResponseEntity<Void> cancelBooking(
            @PathVariable Long id,
            Authentication authentication) {
        String email = authentication.getName();
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        bookingService.cancelBooking(id, email, role);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    @Operation(summary = "Complete service booking (Mechanic/Admin)", description = "Completes the service booking, transitions status to COMPLETED, and logs a service history invoice with cost and remarks.")
    public ResponseEntity<ServiceHistoryResponseDto> completeService(
            @PathVariable Long id,
            @Valid @RequestBody CompleteServiceRequestDto request,
            Authentication authentication) {
        String email = authentication.getName();
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        ServiceHistoryResponseDto history = bookingService.completeService(id, request, email, role);
        return ResponseEntity.ok(history);
    }
}
