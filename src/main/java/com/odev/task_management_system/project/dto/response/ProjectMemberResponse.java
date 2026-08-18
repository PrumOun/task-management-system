package com.odev.task_management_system.project.dto.response;

import com.odev.task_management_system.project.entity.ProjectMember;
import com.odev.task_management_system.user.dto.UserSummaryResponse;

import java.time.LocalDateTime;

public record ProjectMemberResponse(
        Long id,
        UserSummaryResponse user,
        String role,
        LocalDateTime createdAt
) {
    public static ProjectMemberResponse from(ProjectMember member) {
        return new ProjectMemberResponse(
                member.getId(),
                UserSummaryResponse.from(member.getUser()),
                member.getRole().name(),
                member.getCreatedAt()
        );
    }
}
