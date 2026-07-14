package com.system.vehicle.controller;

import com.system.vehicle.dto.ServiceCenterDto;
import com.system.vehicle.service.ServiceCenterService;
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
@RequestMapping("/service-centers")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Service Centers Management", description = "Endpoints for managing physical garage service centers. Admin manages configurations, all authenticated users can query locations.")
public class ServiceCenterController {

    private final ServiceCenterService serviceCenterService;

    public ServiceCenterController(ServiceCenterService serviceCenterService) {
        this.serviceCenterService = serviceCenterService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a service center (Admin Only)")
    public ResponseEntity<ServiceCenterDto> createServiceCenter(@Valid @RequestBody ServiceCenterDto dto) {
        return new ResponseEntity<>(serviceCenterService.createServiceCenter(dto), HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get list of all active service centers")
    public ResponseEntity<List<ServiceCenterDto>> getAllServiceCenters() {
        return ResponseEntity.ok(serviceCenterService.getAllServiceCenters());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get service center details by ID")
    public ResponseEntity<ServiceCenterDto> getServiceCenterById(@PathVariable Long id) {
        return ResponseEntity.ok(serviceCenterService.getServiceCenterById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update service center info (Admin Only)")
    public ResponseEntity<ServiceCenterDto> updateServiceCenter(
            @PathVariable Long id,
            @Valid @RequestBody ServiceCenterDto dto) {
        return ResponseEntity.ok(serviceCenterService.updateServiceCenter(id, dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete service center (Admin Only)")
    public ResponseEntity<Void> deleteServiceCenter(@PathVariable Long id) {
        serviceCenterService.deleteServiceCenter(id);
        return ResponseEntity.noContent().build();
    }
}
