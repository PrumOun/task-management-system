package com.odev.task_management_system.project.dto.response;

import com.odev.task_management_system.project.entity.Project;
import com.odev.task_management_system.user.dto.UserSummaryResponse;

import java.time.LocalDateTime;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        UserSummaryResponse owner,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
){ // not config bean cacheconfig implementation serializable
    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                UserSummaryResponse.from(project.getOwner()),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}
