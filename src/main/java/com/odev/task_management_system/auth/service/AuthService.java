package com.odev.task_management_system.auth.service;

import com.odev.task_management_system.auth.dto.request.LoginRequest;
import com.odev.task_management_system.auth.dto.request.RegisterRequest;
import com.odev.task_management_system.auth.dto.response.AuthResponse;
import com.odev.task_management_system.auth.dto.response.RegisterResponse;
import com.odev.task_management_system.auth.dto.response.UserProfileResponse;
import com.odev.task_management_system.auth.exception.DuplicateResourceException;
import com.odev.task_management_system.security.JwtService;
import com.odev.task_management_system.user.entity.Role;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public RegisterResponse register(RegisterRequest request){
        // Check username and email uniqueness
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Username is already taken");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email is already registered");
        }

        // Hash the password
        String hashedPassword = passwordEncoder.encode(request.password());

        // Build user - role hardcoded, never taken from request
        User user = new User();
        user.setUsername(request.username());
        user.setEmail(request.email());
        user.setPassword(hashedPassword);
        user.setFullName(request.fullName());
        user.setRole(Role.USER);

        // Save user to the database
        User savedUser = userRepository.save(user);
        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getFullName(),
                savedUser.getRole().name()
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request){
        // Find user by username or email
        User user = userRepository.findByUsernameOrEmail(request.usernameOrEmail(), request.usernameOrEmail())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        // Check password
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        String token = jwtService.generateToken(user);
        long expiresInSeconds = jwtService.getExpirationMs() / 1000;

        return new AuthResponse(token, expiresInSeconds);
    }

    public UserProfileResponse getMe(String username){
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User not found" + username));

        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole().name()
        );
    }
}
