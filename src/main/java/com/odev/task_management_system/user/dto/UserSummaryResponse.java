package com.odev.task_management_system.user.dto;

import com.odev.task_management_system.user.entity.User;

public record UserSummaryResponse(
    Long id,
    String username
){
    public static UserSummaryResponse from(User user) {
        return new UserSummaryResponse(user.getId(), user.getUsername());
    }
}
