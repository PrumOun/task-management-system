package com.odev.task_management_system.task.dto.response;

import com.odev.task_management_system.user.dto.UserSummaryResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record TaskResponse(
        Long id,
        String title,
        String description,
        String status,
        String priority,
        LocalDate dueDate,
        Long projectId,
        UserSummaryResponse createdBy,
        List<TaskAssigneeResponse> assignees,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
){ } // not config bean cacheconfig implementation serializable
