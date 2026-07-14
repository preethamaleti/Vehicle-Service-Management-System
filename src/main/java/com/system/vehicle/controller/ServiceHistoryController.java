package com.system.vehicle.controller;

import com.system.vehicle.dto.ServiceHistoryResponseDto;
import com.system.vehicle.service.ServiceHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/history")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Service History Module", description = "Endpoints for viewing completed service history reports, filtered by customers or vehicles.")
public class ServiceHistoryController {

    private final ServiceHistoryService historyService;

    public ServiceHistoryController(ServiceHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get list of service history records", description = "Retrieves paginated history invoices. Admins see all. Customers see their own. Mechanics see histories for jobs they serviced.")
    public ResponseEntity<Page<ServiceHistoryResponseDto>> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "completedDate,desc") String sort,
            Authentication authentication) {

        String email = authentication.getName();
        String role = authentication.getAuthorities().iterator().next().getAuthority();

        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams[1].equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));

        return ResponseEntity.ok(historyService.getHistory(email, role, pageable));
    }

    @GetMapping("/{vehicleId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get service history by Vehicle ID", description = "Retrieves all completed service history invoices for a specific vehicle. Access restricted to owner customer, mechanics, or admins.")
    public ResponseEntity<Page<ServiceHistoryResponseDto>> getHistoryByVehicle(
            @PathVariable Long vehicleId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "completedDate,desc") String sort,
            Authentication authentication) {

        String email = authentication.getName();
        String role = authentication.getAuthorities().iterator().next().getAuthority();

        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams[1].equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));

        return ResponseEntity.ok(historyService.getHistoryByVehicle(vehicleId, email, role, pageable));
    }
}
