package com.system.vehicle.controller;

import com.system.vehicle.dto.ServiceTypeDto;
import com.system.vehicle.service.ServiceTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/service-types")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Service Types Management", description = "Endpoints for configuring service packages (e.g. Brake Service, Engine Repair). Admin manages modifications, all users can query.")
public class ServiceTypeController {

    private final ServiceTypeService serviceTypeService;

    public ServiceTypeController(ServiceTypeService serviceTypeService) {
        this.serviceTypeService = serviceTypeService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a service type package (Admin Only)")
    public ResponseEntity<ServiceTypeDto> createServiceType(@Valid @RequestBody ServiceTypeDto dto) {
        return new ResponseEntity<>(serviceTypeService.createServiceType(dto), HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get list of all available service types")
    public ResponseEntity<List<ServiceTypeDto>> getAllServiceTypes() {
        return ResponseEntity.ok(serviceTypeService.getAllServiceTypes());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get details of a service type by ID")
    public ResponseEntity<ServiceTypeDto> getServiceTypeById(@PathVariable Long id) {
        return ResponseEntity.ok(serviceTypeService.getServiceTypeById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a service type package (Admin Only)")
    public ResponseEntity<ServiceTypeDto> updateServiceType(
            @PathVariable Long id,
            @Valid @RequestBody ServiceTypeDto dto) {
        return ResponseEntity.ok(serviceTypeService.updateServiceType(id, dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a service type package (Admin Only)")
    public ResponseEntity<Void> deleteServiceType(@PathVariable Long id) {
        serviceTypeService.deleteServiceType(id);
        return ResponseEntity.noContent().build();
    }
}
