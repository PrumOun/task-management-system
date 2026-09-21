package com.odev.task_management_system.attachment.dto.response;

import com.odev.task_management_system.attachment.entity.Attachment;
import com.odev.task_management_system.user.dto.UserSummaryResponse;

import java.time.LocalDateTime;

public record AttachmentResponse(
        Long id,
        String fileName,
        String contentType,
        Long fileSize,
        UserSummaryResponse uploadedBy,
        LocalDateTime uploadedAt
) {
    public static AttachmentResponse from(Attachment attachment) {
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getFileName(),
                attachment.getContentType(),
                attachment.getFileSize(),
                UserSummaryResponse.from(attachment.getUploadedBy()),
                attachment.getUploadedAt()
        );
    }
}
