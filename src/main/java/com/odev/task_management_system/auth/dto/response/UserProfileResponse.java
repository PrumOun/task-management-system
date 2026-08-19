package com.odev.task_management_system.auth.dto.response;

public record UserProfileResponse(
        Long id,
        String username,
        String email,
        String fullName,
        String role
) {}
