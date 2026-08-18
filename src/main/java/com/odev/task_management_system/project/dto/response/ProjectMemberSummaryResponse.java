package com.odev.task_management_system.project.dto.response;

import com.odev.task_management_system.project.entity.ProjectMember;

public record ProjectMemberSummaryResponse(
        Long userId,
        String userName,
        String role
) {
    public static ProjectMemberSummaryResponse from(ProjectMember member){
        return new ProjectMemberSummaryResponse(
                member.getUser().getId(),
                member.getUser().getUsername(),
                member.getRole().name()
        );
    }
}
