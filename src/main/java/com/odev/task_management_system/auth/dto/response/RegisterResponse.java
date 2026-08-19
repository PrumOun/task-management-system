package com.odev.task_management_system.auth.dto.response;

public record RegisterResponse(
        Long userId,
        String username,
        String email,
        String fullName,
        String role
) {
}
