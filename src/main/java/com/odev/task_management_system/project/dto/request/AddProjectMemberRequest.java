package com.odev.task_management_system.project.dto.request;

import com.odev.task_management_system.project.entity.ProjectMemberRole;
import jakarta.validation.constraints.NotNull;

public record AddProjectMemberRequest(
        @NotNull(message = "userId is required")
        Long userId,

        @NotNull(message = "role is required")
        ProjectMemberRole role
) {}
