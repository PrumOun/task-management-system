package com.odev.task_management_system.task.dto.response;

public record TaskAssigneeResponse(
        Long userId,
        String username,
        String role
){ } // not config bean cacheconfig implementation serializable
