package com.system.vehicle.controller;

import com.system.vehicle.dto.MechanicRequestDto;
import com.system.vehicle.dto.MechanicResponseDto;
import com.system.vehicle.dto.MechanicUpdateDto;
import com.system.vehicle.service.MechanicService;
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
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/mechanics")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Mechanic Module", description = "Endpoints for managing mechanics. Admin manages creations and deletions, authenticated users can query.")
public class MechanicController {

    private final MechanicService mechanicService;

    public MechanicController(MechanicService mechanicService) {
        this.mechanicService = mechanicService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Register a new Mechanic (Admin Only)", description = "Registers a new mechanic user and creates their specialized profile in the system.")
    public ResponseEntity<MechanicResponseDto> createMechanic(@Valid @RequestBody MechanicRequestDto request) {
        MechanicResponseDto mechanic = mechanicService.createMechanic(request);
        return new ResponseEntity<>(mechanic, HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get list of mechanics", description = "Retrieves a paginated list of all active mechanics, useful for choosing specialized staff.")
    public ResponseEntity<Page<MechanicResponseDto>> getAllMechanics(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id,asc") String sort) {

        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams[1].equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));

        return ResponseEntity.ok(mechanicService.getAllMechanics(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER', 'MECHANIC')")
    @Operation(summary = "Get mechanic details by ID", description = "Fetches details of a single mechanic by their ID.")
    public ResponseEntity<MechanicResponseDto> getMechanicById(@PathVariable Long id) {
        return ResponseEntity.ok(mechanicService.getMechanicById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')") // Simplifying to Admin only for updating specializations
    @Operation(summary = "Update mechanic profile details (Admin Only)", description = "Allows updating mechanic name, specialization and experience.")
    public ResponseEntity<MechanicResponseDto> updateMechanic(
            @PathVariable Long id,
            @Valid @RequestBody MechanicUpdateDto requestDto) {
        return ResponseEntity.ok(mechanicService.updateMechanic(id, requestDto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete mechanic profile (Admin Only)", description = "Deletes a mechanic user account and profile from the database.")
    public ResponseEntity<Void> deleteMechanic(@PathVariable Long id) {
        mechanicService.deleteMechanic(id);
        return ResponseEntity.noContent().build();
    }
}
