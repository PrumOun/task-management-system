package com.odev.task_management_system.attachment.repository;

import com.odev.task_management_system.attachment.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findAllByTask_Id(Long taskId);
    Optional<Attachment> findByIdAndTask_Id(Long id, Long taskId);
}
