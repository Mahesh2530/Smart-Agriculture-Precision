package com.agriculture.authentication.service;

import com.agriculture.authentication.dto.LoginRequest;
import com.agriculture.authentication.dto.RegisterRequest;
import com.agriculture.authentication.entity.User;
import com.agriculture.authentication.repository.UserRepository;
import com.agriculture.authentication.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registersNormalizedFarmerWithEncodedPassword() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername(" farmer ");
        request.setEmail(" FARMER@EXAMPLE.COM ");
        request.setPassword("password123");
        when(passwordEncoder.encode("password123")).thenReturn("encoded");

        assertEquals("User registered successfully", authService.register(request));

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User saved = userCaptor.getValue();
        assertEquals("farmer", saved.getUsername());
        assertEquals("farmer@example.com", saved.getEmail());
        assertEquals("encoded", saved.getPassword());
        assertEquals("FARMER", saved.getRole());
    }

    @Test
    void rejectsDuplicateUsername() {
        RegisterRequest request = registrationRequest();
        when(userRepository.existsByUsername("farmer")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateEmail() {
        RegisterRequest request = registrationRequest();
        when(userRepository.existsByUsername("farmer")).thenReturn(false);
        when(userRepository.existsByEmail("farmer@example.com")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void successfulLoginReturnsJwtForStoredUserRole() {
        LoginRequest request = new LoginRequest();
        request.setUsername(" farmer ");
        request.setPassword("password123");
        User user = new User(1L, "farmer", "encoded", "farmer@example.com", "FARMER");
        when(userRepository.findByUsername("farmer")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "encoded")).thenReturn(true);
        when(jwtService.generateToken("farmer", "FARMER")).thenReturn("signed-token");

        assertEquals("signed-token", authService.login(request));
    }

    @Test
    void successfulLoginAcceptsNormalizedEmail() {
        LoginRequest request = new LoginRequest();
        request.setEmail(" FARMER@EXAMPLE.COM ");
        request.setPassword("password123");
        User user = new User(1L, "farmer", "encoded", "farmer@example.com", "FARMER");
        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "encoded")).thenReturn(true);
        when(jwtService.generateToken("farmer", "FARMER")).thenReturn("signed-token");

        assertEquals("signed-token", authService.login(request));
        verify(userRepository).findByEmail("farmer@example.com");
    }

    @Test
    void rejectsWrongPassword() {
        LoginRequest request = new LoginRequest();
        request.setUsername("farmer");
        request.setPassword("wrong");
        User user = new User(1L, "farmer", "encoded", "farmer@example.com", "FARMER");
        when(userRepository.findByUsername("farmer")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    private RegisterRequest registrationRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("farmer");
        request.setEmail("farmer@example.com");
        request.setPassword("password123");
        return request;
    }
}
