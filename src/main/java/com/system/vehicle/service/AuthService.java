package com.system.vehicle.service;

import com.system.vehicle.dto.*;
import com.system.vehicle.entity.Customer;
import com.system.vehicle.entity.Role;
import com.system.vehicle.entity.User;
import com.system.vehicle.exception.DuplicateEmailException;
import com.system.vehicle.exception.InvalidCredentialsException;
import com.system.vehicle.mapper.EntityMapper;
import com.system.vehicle.repository.CustomerRepository;
import com.system.vehicle.repository.UserRepository;
import com.system.vehicle.security.JwtTokenProvider;
import com.system.vehicle.security.UserDetailsImpl;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    private final EntityMapper entityMapper;

    public AuthService(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            AuthenticationManager authenticationManager,
            EntityMapper entityMapper) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.authenticationManager = authenticationManager;
        this.entityMapper = entityMapper;
    }

    @Transactional
    public CustomerResponseDto registerCustomer(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Email address is already in use: " + request.getEmail());
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.CUSTOMER)
                .build();

        Customer customer = Customer.builder()
                .user(user)
                .phone(request.getPhone())
                .address(request.getAddress())
                .build();

        Customer savedCustomer = customerRepository.save(customer);
        return entityMapper.toCustomerResponse(savedCustomer);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);

            String accessToken = jwtTokenProvider.generateAccessToken(authentication);
            String refreshToken = jwtTokenProvider.generateRefreshToken(authentication);

            UserDetailsImpl userPrincipal = (UserDetailsImpl) authentication.getPrincipal();
            User user = userPrincipal.getUser();

            return new AuthResponse(
                    accessToken,
                    refreshToken,
                    user.getId(),
                    user.getEmail(),
                    user.getName(),
                    user.getRole().name()
            );
        } catch (BadCredentialsException ex) {
            throw new InvalidCredentialsException("Invalid email or password");
        }
    }

    @Transactional(readOnly = true)
    public TokenRefreshResponse refreshToken(RefreshRequest request) {
        String refreshToken = request.getRefreshToken();

        if (jwtTokenProvider.validateToken(refreshToken)) {
            String email = jwtTokenProvider.getUsernameFromJwt(refreshToken);
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new InvalidCredentialsException("Invalid token user"));

            // Generate new access and refresh tokens
            String newAccessToken = jwtTokenProvider.generateTokenFromUsername(email, 86400000); // 24 hours
            String newRefreshToken = jwtTokenProvider.generateTokenFromUsername(email, 604800000); // 7 days

            return new TokenRefreshResponse(newAccessToken, newRefreshToken);
        } else {
            throw new InvalidCredentialsException("Refresh token has expired or is invalid");
        }
    }
}
