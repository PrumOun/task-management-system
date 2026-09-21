package com.odev.task_management_system.attachment.service;

import com.odev.task_management_system.attachment.dto.response.AttachmentResponse;
import com.odev.task_management_system.attachment.entity.Attachment;
import com.odev.task_management_system.attachment.repository.AttachmentRepository;
import com.odev.task_management_system.project.entity.ProjectMemberRole;
import com.odev.task_management_system.project.repository.ProjectMemberRepository;
import com.odev.task_management_system.task.entity.Task;
import com.odev.task_management_system.task.repository.TaskRepository;
import com.odev.task_management_system.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AttachmentService {
    private final AttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    @Transactional
    public AttachmentResponse upload(
            Long projectId,
            Long taskId,
            MultipartFile file,
            Long currentUserId
    ){
        // Check
        requireEditPermission(projectId, currentUserId);
        Task task = findExistingTask(projectId, taskId);
        if (file.isEmpty()){
            throw new IllegalArgumentException("Cannot upload an empty file");
        }
        // Store physical file
        String storedFilename = fileStorageService.store(file);
        // Create attachment entity
        Attachment attachment = new Attachment();
        attachment.setFileName(file.getOriginalFilename());
        attachment.setStoredFileName(storedFilename);
        attachment.setContentType(file.getContentType());
        attachment.setFileSize(file.getSize());
        attachment.setTask(task);
        attachment.setUploadedBy(userRepository.getReferenceById(currentUserId));
        // Save and Return
        Attachment saved = attachmentRepository.save(attachment);
        return AttachmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> listAttachments(
            Long projectId,
            Long taskId,
            Long currentUserId
    ){
        requireMembership(projectId, currentUserId);
        Task task = findExistingTask(projectId, taskId);

        return attachmentRepository.findAllByTask_Id(taskId)
                .stream()
                .map(AttachmentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Attachment getForDownload(
            Long projectId,
            Long taskId,
            Long attachmentId,
            Long currentUserId
    ){
        requireMembership(projectId, currentUserId);
        Task task = findExistingTask(projectId, taskId);

        return attachmentRepository.findByIdAndTask_Id(attachmentId, taskId)
                .orElseThrow(() -> new EntityNotFoundException("Attachment not found: " + attachmentId));
    }

    public Resource loadFile(Attachment attachment){
        return fileStorageService.load(attachment.getStoredFileName());
    }

    @Transactional
    public void deleteAttachment(
            Long projectId,
            Long taskId,
            Long attachmentId,
            Long currentUserId
    ){
        // Check permissions, existing task, existing attachment and whether the current user is the uploader or project owner
        requireMembership(projectId, currentUserId);
        Task task = findExistingTask(projectId, taskId);
        Attachment attachment = attachmentRepository.findByIdAndTask_Id(attachmentId, taskId)
                .orElseThrow(() -> new EntityNotFoundException("Attachment not found: " + attachmentId));
        boolean isAuthor = attachment.getUploadedBy().getId().equals(currentUserId);
        boolean isOwner = getRole(projectId, currentUserId) == ProjectMemberRole.OWNER;
        if (!isAuthor && !isOwner){
            throw new AccessDeniedException("Only the attachment uploader or project owner can delete this attachment");
        }

        // Delete physical file
        fileStorageService.delete(attachment.getStoredFileName());
        // Delete entity
        attachmentRepository.delete(attachment);
    }

    private void requireEditPermission(Long projectId, Long currentUserId){
        ProjectMemberRole role = getRole(projectId, currentUserId);
        if (role == null){
            throw new AccessDeniedException("You are not a member of this project");
        }
        if (role == ProjectMemberRole.VIEWER){
            throw new AccessDeniedException("Viewers cannot upload attachments");
        }
    }

    private ProjectMemberRole getRole(Long projectId, Long currentUserId){
        return projectMemberRepository.findByProject_IdAndUser_Id(projectId, currentUserId)
                .map(member -> member.getRole())
                .orElse(null);
    }

    private Task findExistingTask(Long projectId, Long taskId){
        Task task = taskRepository.findByIdAndDeletedFalse(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task not found: " + taskId));

        if (!task.getProject().getId().equals(projectId)){
            throw new EntityNotFoundException("Task " + taskId + " does not belong to project " + projectId);
        }

        return task;
    }

    private void requireMembership(Long projectId, Long currentUserId){
        boolean isMember = projectMemberRepository.existsByProject_IdAndUser_Id(projectId, currentUserId);
        if (!isMember){
            throw new AccessDeniedException("You are not a member of this project");
        }
    }
}
