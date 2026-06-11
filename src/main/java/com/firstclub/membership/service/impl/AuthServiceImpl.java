package com.firstclub.membership.service.impl;

import com.firstclub.membership.dto.request.LoginRequest;
import com.firstclub.membership.dto.request.RegisterRequest;
import com.firstclub.membership.dto.response.AuthResponse;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.exception.BusinessException;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.repository.UserRepository;
import com.firstclub.membership.security.JwtUtil;
import com.firstclub.membership.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    public AuthResponse register(RegisterRequest request) {

        // Check email isn't already taken
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException(
                    "Email already registered: " + request.getEmail()
            );
        }

        // Hash the password before storing — never store plain text
        // BCrypt generates a different hash every time (due to salt)
        // but passwordEncoder.matches() can still verify it
        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .createdAt(LocalDateTime.now())
                .build();

        User saved = userRepository.save(user);
        log.info("Registered new user: {}", saved.getEmail());

        if (saved.getId() == null) {
            throw new BusinessException("Failed to create user account — database did not return an ID");
        }

        String token = jwtUtil.generateToken(saved.getId(), saved.getEmail());

        return AuthResponse.builder()
                .token(token)
                .userId(saved.getId())
                .email(saved.getEmail())
                .name(saved.getName())
                .message("Registration successful")
                .build();
    }

    @Override
    public AuthResponse login(LoginRequest request) {

        // Find user by email
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No account found with email: " + request.getEmail()
                ));

        // Verify password against the stored BCrypt hash
        // passwordEncoder.matches(rawPassword, hashedPassword)
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException("Invalid password");
        }

        if (user.getId() == null) {
            throw new BusinessException("Account data is corrupted — please contact support");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getEmail());
        log.info("User logged in: {}", user.getEmail());

        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .message("Login successful")
                .build();
    }
}