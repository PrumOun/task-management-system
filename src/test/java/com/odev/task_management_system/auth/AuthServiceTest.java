package com.odev.task_management_system.auth;

import com.odev.task_management_system.auth.dto.response.AuthResponse;
import com.odev.task_management_system.auth.dto.request.LoginRequest;
import com.odev.task_management_system.auth.dto.request.RegisterRequest;
import com.odev.task_management_system.auth.dto.response.RegisterResponse;
import com.odev.task_management_system.auth.exception.DuplicateResourceException;
import com.odev.task_management_system.auth.service.AuthService;
import com.odev.task_management_system.security.JwtService;
import com.odev.task_management_system.user.entity.Role;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private JwtService jwtService;
    @Spy
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    @InjectMocks
    private AuthService authService;

    // ---------- register() ----------

    @Test
    void register_success() {
        RegisterRequest request = new RegisterRequest(
                "mario", "mario@example.com", "password123", "Mario");

        when(userRepository.existsByUsername("mario")).thenReturn(false);
        when(userRepository.existsByEmail("mario@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        RegisterResponse response = authService.register(request);

        assertThat(response.userId()).isEqualTo(1L);
        assertThat(response.username()).isEqualTo("mario");
        assertThat(response.role()).isEqualTo("USER");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_duplicateUsername_throwsException() {
        RegisterRequest request = new RegisterRequest(
                "mario", "mario@example.com", "password123", "Mario");

        when(userRepository.existsByUsername("mario")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Username is already taken");

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_duplicateEmail_throwsException() {
        RegisterRequest request = new RegisterRequest(
                "mario", "mario@example.com", "password123", "Mario");

        when(userRepository.existsByUsername("mario")).thenReturn(false);
        when(userRepository.existsByEmail("mario@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Email is already registered");

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_passwordIsEncoded_notStoredAsPlaintext() {
        RegisterRequest request = new RegisterRequest(
                "mario", "mario@example.com", "password123", "Mario");

        when(userRepository.existsByUsername("mario")).thenReturn(false);
        when(userRepository.existsByEmail("mario@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.register(request);

        verify(userRepository).save(argThat(savedUser ->
                !savedUser.getPassword().equals("password123") &&
                        passwordEncoder.matches("password123", savedUser.getPassword())
        ));
    }

    // ---------- login() ----------

    @Test
    void login_success() {
        LoginRequest request = new LoginRequest("mario", "password123");

        User user = new User();
        user.setId(1L);
        user.setUsername("mario");
        user.setPassword(passwordEncoder.encode("password123"));
        user.setRole(Role.USER);

        when(userRepository.findByUsernameOrEmail("mario", "mario"))
                .thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("fake-jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3_600_000L);

        AuthResponse response = authService.login(request);

        assertThat(response.token()).isEqualTo("fake-jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
    }

    @Test
    void login_wrongPassword_throwsBadCredentials() {
        LoginRequest request = new LoginRequest("mario", "wrongpassword");

        User user = new User();
        user.setUsername("mario");
        user.setPassword(passwordEncoder.encode("password123"));
        user.setRole(Role.USER);

        when(userRepository.findByUsernameOrEmail("mario", "mario"))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid credentials");

        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void login_userNotFound_throwsBadCredentials() {
        LoginRequest request = new LoginRequest("ghost", "password123");

        when(userRepository.findByUsernameOrEmail("ghost", "ghost"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid credentials");
    }
}
