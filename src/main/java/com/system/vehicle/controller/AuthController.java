package com.system.vehicle.controller;

import com.system.vehicle.dto.*;
import com.system.vehicle.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Authentication Module", description = "Endpoints for registering customers, authenticating users, and refreshing JWT tokens.")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new Customer account", description = "Allows a new customer to register by providing credentials, phone, and address details.")
    public ResponseEntity<CustomerResponseDto> register(@Valid @RequestBody RegisterRequest request) {
        CustomerResponseDto customer = authService.registerCustomer(request);
        return new ResponseEntity<>(customer, HttpStatus.CREATED);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user credentials", description = "Authenticates user email and password, returning access and refresh JWT tokens on success.")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh expired access token", description = "Validates the refresh token and returns a new set of access and refresh tokens.")
    public ResponseEntity<TokenRefreshResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        TokenRefreshResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(response);
    }
}
