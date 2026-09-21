package com.odev.task_management_system.comment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentCreateRequest(
        @NotBlank(message = "Comment message is required")
        @Size(max = 2000, message = "Comment must not exceed 2000 characters")
        String message
) {
}
