package com.agriculture.authentication.service;

import com.agriculture.authentication.dto.LoginRequest;
import com.agriculture.authentication.dto.RegisterRequest;
import com.agriculture.authentication.entity.User;
import com.agriculture.authentication.repository.UserRepository;
import com.agriculture.authentication.security.JwtService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public String register(RegisterRequest request) {

        if (userRepository.existsByUsername(
                request.getUsername().trim())) {

            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }

        if (userRepository.existsByEmail(
                request.getEmail().trim().toLowerCase(Locale.ROOT))) {

            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }

        User user = new User();

        user.setUsername(request.getUsername().trim());

        user.setPassword(
                passwordEncoder.encode(
                        request.getPassword()
                )
        );

        user.setEmail(request.getEmail().trim().toLowerCase(Locale.ROOT));
        user.setRole("FARMER");

        userRepository.save(user);

        return "User registered successfully";
    }

    public String login(LoginRequest request) {

        boolean hasUsername = request.getUsername() != null
                && !request.getUsername().isBlank();
        boolean hasEmail = request.getEmail() != null
                && !request.getEmail().isBlank();
        if (hasUsername == hasEmail) {
            throw invalidCredentials();
        }

        User user = (hasUsername
                ? userRepository.findByUsername(request.getUsername().trim())
                : userRepository.findByEmail(request.getEmail().trim().toLowerCase(Locale.ROOT)))
                .orElseThrow(this::invalidCredentials);

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw invalidCredentials();
        }

        return jwtService.generateToken(
                user.getUsername(),
                user.getRole()
        );
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Invalid username or password");
    }
}