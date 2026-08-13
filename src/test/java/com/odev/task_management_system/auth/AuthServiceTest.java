package com.odev.task_management_system.auth;

import com.odev.task_management_system.auth.dto.RegisterRequest;
import com.odev.task_management_system.auth.service.AuthService;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Spy
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    @InjectMocks
    private AuthService authService;

    @Test
    void register_hashesPassword_andSetsRoleUser() {
        RegisterRequest request = new RegisterRequest(
                "newuser", "new@example.com", "plainPassword123", "New User");

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        var response = authService.register(request);

        assertThat(response.role()).isEqualTo("USER");
        assertThat(response.username()).isEqualTo("newuser");

        verify(userRepository).save(argThat(savedUser ->
                !savedUser.getPassword().equals("plainPassword123") &&
                        passwordEncoder.matches("plainPassword123", savedUser.getPassword())
        ));
    }
}
