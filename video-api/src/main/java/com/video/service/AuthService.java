package com.video.service;

import com.video.dto.AuthResponse;
import com.video.dto.LoginRequest;
import com.video.dto.RegisterRequest;
import com.video.model.User;
import com.video.repository.UserRepository;
import com.video.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service

@RequiredArgsConstructor

public class AuthService {

        private final UserRepository userRepository;

        private final JwtService jwtService;

        private final PasswordEncoder passwordEncoder;

        private final AuthenticationManager authenticationManager;

        @Transactional
        public AuthResponse register(RegisterRequest request) {
                log.info("Registration attempt for email: {}", request.getEmail());

                if (userRepository.existsByEmail(request.getEmail())) {
                        log.warn("Registration failed - email already exists: {}", request.getEmail());
                        throw new RuntimeException("Email already in use");

                }

                String hashedPassword = passwordEncoder.encode(request.getPassword());

                User user = User.builder()
                                .name(request.getName())

                                .email(request.getEmail())

                                .password(hashedPassword)

                                .build();

                User savedUser = userRepository.save(user);

                log.info("User registered successfully: {} (id: {})",
                                savedUser.getEmail(), savedUser.getId());

                String token = jwtService.generateToken(savedUser);

                return AuthResponse.builder()
                                .token(token)
                                .userId(savedUser.getId())
                                .email(savedUser.getEmail())
                                .name(savedUser.getName())
                                .build();

        }

        public AuthResponse login(LoginRequest request) {
                log.info("Login attempt for email: {}", request.getEmail());

                authenticationManager.authenticate(
                                new UsernamePasswordAuthenticationToken(
                                                request.getEmail(),

                                                request.getPassword()

                                ));
                User user = userRepository.findByEmail(request.getEmail())
                                .orElseThrow(() -> new RuntimeException("User not found"));

                log.info("Login successful for: {} (id: {})", user.getEmail(), user.getId());

                String token = jwtService.generateToken(user);
                return AuthResponse.builder()
                                .token(token)
                                .userId(user.getId())
                                .email(user.getEmail())
                                .name(user.getName())
                                .build();
        }
}
