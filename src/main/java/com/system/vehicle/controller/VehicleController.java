package com.system.vehicle.controller;

import com.system.vehicle.dto.VehicleRequestDto;
import com.system.vehicle.dto.VehicleResponseDto;
import com.system.vehicle.service.VehicleService;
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
@RequestMapping("/vehicles")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Vehicle Module", description = "Endpoints to register, update, delete, view, and list customer vehicles.")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Register a new vehicle", description = "Allows an authenticated customer to register a vehicle to their account. Checks unique VIN and Registration No.")
    public ResponseEntity<VehicleResponseDto> registerVehicle(
            @Valid @RequestBody VehicleRequestDto request,
            Authentication authentication) {
        String email = authentication.getName();
        VehicleResponseDto vehicle = vehicleService.registerVehicle(request, email);
        return new ResponseEntity<>(vehicle, HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get list of vehicles", description = "Lists registered vehicles. Admins and Mechanics see all vehicles. Customers only see their own registered vehicles.")
    public ResponseEntity<Page<VehicleResponseDto>> getVehicles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id,asc") String sort,
            Authentication authentication) {

        String email = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_MECHANIC"));

        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams[1].equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));

        return ResponseEntity.ok(vehicleService.getVehicles(email, isAdmin, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get vehicle by ID", description = "Retrieves details of a vehicle by ID. Allowed for Owner Customer, Mechanic, or Admin.")
    public ResponseEntity<VehicleResponseDto> getVehicleById(
            @PathVariable Long id,
            Authentication authentication) {
        String email = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_MECHANIC"));

        return ResponseEntity.ok(vehicleService.getVehicleById(id, email, isAdmin));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    @Operation(summary = "Update vehicle details", description = "Allows modifying vehicle attributes. Checks uniqueness constraint updates.")
    public ResponseEntity<VehicleResponseDto> updateVehicle(
            @PathVariable Long id,
            @Valid @RequestBody VehicleRequestDto request,
            Authentication authentication) {
        String email = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        return ResponseEntity.ok(vehicleService.updateVehicle(id, request, email, isAdmin));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    @Operation(summary = "Delete registered vehicle", description = "Removes a vehicle registry from the system. Allowed for Owner Customer or Admin.")
    public ResponseEntity<Void> deleteVehicle(
            @PathVariable Long id,
            Authentication authentication) {
        String email = authentication.getName();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        vehicleService.deleteVehicle(id, email, isAdmin);
        return ResponseEntity.noContent().build();
    }
}
