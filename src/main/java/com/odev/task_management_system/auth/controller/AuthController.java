package com.odev.task_management_system.auth.controller;

import com.odev.task_management_system.auth.dto.request.LoginRequest;
import com.odev.task_management_system.auth.dto.request.RegisterRequest;
import com.odev.task_management_system.auth.dto.response.AuthResponse;
import com.odev.task_management_system.auth.dto.response.RegisterResponse;
import com.odev.task_management_system.auth.dto.response.UserProfileResponse;
import com.odev.task_management_system.auth.service.AuthService;
import com.odev.task_management_system.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> me(@AuthenticationPrincipal UserPrincipal principal){
        UserProfileResponse response = authService.getMe(principal.getUsername());
        return ResponseEntity.ok(response);
    }
}
