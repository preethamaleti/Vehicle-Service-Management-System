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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private EntityMapper entityMapper;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setName("John Doe");
        registerRequest.setEmail("john@example.com");
        registerRequest.setPassword("password123");
        registerRequest.setPhone("1234567890");
        registerRequest.setAddress("123 Main St");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("john@example.com");
        loginRequest.setPassword("password123");
    }

    @Test
    void registerCustomer_Success() {
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(registerRequest.getPassword())).thenReturn("encodedPassword");
        
        Customer customer = Customer.builder()
                .id(1L)
                .user(User.builder().name("John Doe").email("john@example.com").password("encodedPassword").role(Role.CUSTOMER).build())
                .phone("1234567890")
                .address("123 Main St")
                .build();
                
        when(customerRepository.save(any(Customer.class))).thenReturn(customer);
        
        CustomerResponseDto responseDto = CustomerResponseDto.builder()
                .id(1L)
                .name("John Doe")
                .email("john@example.com")
                .phone("1234567890")
                .address("123 Main St")
                .build();
        when(entityMapper.toCustomerResponse(any(Customer.class))).thenReturn(responseDto);

        CustomerResponseDto result = authService.registerCustomer(registerRequest);

        assertNotNull(result);
        assertEquals("john@example.com", result.getEmail());
        verify(customerRepository, times(1)).save(any(Customer.class));
    }

    @Test
    void registerCustomer_DuplicateEmail_ThrowsException() {
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> authService.registerCustomer(registerRequest));
        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    void login_Success() {
        Authentication authentication = mock(Authentication.class);
        UserDetailsImpl userDetails = new UserDetailsImpl(User.builder()
                .id(1L)
                .name("John Doe")
                .email("john@example.com")
                .password("encodedPassword")
                .role(Role.CUSTOMER)
                .build());
                
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(jwtTokenProvider.generateAccessToken(authentication)).thenReturn("accessToken");
        when(jwtTokenProvider.generateRefreshToken(authentication)).thenReturn("refreshToken");

        AuthResponse result = authService.login(loginRequest);

        assertNotNull(result);
        assertEquals("accessToken", result.getAccessToken());
        assertEquals("refreshToken", result.getRefreshToken());
        assertEquals("john@example.com", result.getEmail());
        assertEquals("CUSTOMER", result.getRole());
    }

    @Test
    void login_BadCredentials_ThrowsException() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(InvalidCredentialsException.class, () -> authService.login(loginRequest));
    }

    @Test
    void refreshToken_Success() {
        RefreshRequest refreshRequest = new RefreshRequest();
        refreshRequest.setRefreshToken("validRefreshToken");

        when(jwtTokenProvider.validateToken("validRefreshToken")).thenReturn(true);
        when(jwtTokenProvider.getUsernameFromJwt("validRefreshToken")).thenReturn("john@example.com");
        
        User user = User.builder().email("john@example.com").build();
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateTokenFromUsername(eq("john@example.com"), anyLong())).thenReturn("newToken");

        TokenRefreshResponse result = authService.refreshToken(refreshRequest);

        assertNotNull(result);
        assertEquals("newToken", result.getAccessToken());
        assertEquals("newToken", result.getRefreshToken());
    }

    @Test
    void refreshToken_InvalidToken_ThrowsException() {
        RefreshRequest refreshRequest = new RefreshRequest();
        refreshRequest.setRefreshToken("invalidRefreshToken");

        when(jwtTokenProvider.validateToken("invalidRefreshToken")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> authService.refreshToken(refreshRequest));
    }
}
