package com.odev.task_management_system.comment.dto.response;

import com.odev.task_management_system.comment.entity.Comment;
import com.odev.task_management_system.user.dto.UserSummaryResponse;

import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        String message,
        UserSummaryResponse user,
        LocalDateTime createdAt
) {
    public static CommentResponse from(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getMessage(),
                UserSummaryResponse.from(comment.getUser()),
                comment.getCreatedAt()
        );
    }
}
