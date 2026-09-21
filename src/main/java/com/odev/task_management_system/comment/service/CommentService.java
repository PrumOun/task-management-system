package com.odev.task_management_system.comment.service;

import com.odev.task_management_system.comment.dto.request.CommentCreateRequest;
import com.odev.task_management_system.comment.dto.response.CommentResponse;
import com.odev.task_management_system.comment.entity.Comment;
import com.odev.task_management_system.comment.repository.CommentRepository;
import com.odev.task_management_system.project.entity.ProjectMemberRole;
import com.odev.task_management_system.project.repository.ProjectMemberRepository;
import com.odev.task_management_system.task.entity.Task;
import com.odev.task_management_system.task.repository.TaskRepository;
import com.odev.task_management_system.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;

    @Transactional
    public CommentResponse createComment(Long projectId, Long taskId, CommentCreateRequest request, Long currentUserId) {
        requireMembership(projectId, currentUserId);
        Task task = findExistingTask(projectId, taskId);

        Comment comment = new Comment();
        comment.setMessage(request.message());
        comment.setTask(task);
        comment.setUser(userRepository.getReferenceById(currentUserId));

        Comment saved = commentRepository.save(comment);
        return CommentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> listComments(Long projectId, Long taskId, Long currentUserId) {
        requireMembership(projectId, currentUserId);
        findExistingTask(projectId, taskId);

        return commentRepository.findAllByTask_IdOrderByCreatedAtAsc(taskId)
                .stream()
                .map(CommentResponse::from)
                .toList();
    }

    @Transactional
    public void deleteComment(Long projectId, Long taskId, Long commentId, Long currentUserId) {
        requireMembership(projectId, currentUserId);
        findExistingTask(projectId, taskId);

        Comment comment = commentRepository.findByIdAndTask_Id(commentId, taskId)
                .orElseThrow(() -> new EntityNotFoundException("Comment not found: " + commentId));

        boolean isAuthor = comment.getUser().getId().equals(currentUserId);
        boolean isOwner = getRole(projectId, currentUserId) == ProjectMemberRole.OWNER;

        if (!isAuthor && !isOwner) {
            throw new AccessDeniedException("Only the comment author or project owner can delete this comment");
        }

        commentRepository.delete(comment);
    }

    private Task findExistingTask(Long projectId, Long taskId) {
        Task task = taskRepository.findByIdAndDeletedFalse(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task not found: " + taskId));
        if (!task.getProject().getId().equals(projectId)) {
            throw new EntityNotFoundException("Task not found in this project: " + taskId);
        }
        return task;
    }

    private void requireMembership(Long projectId, Long currentUserId) {
        boolean isMember = projectMemberRepository.existsByProject_IdAndUser_Id(projectId, currentUserId);
        if (!isMember) {
            throw new AccessDeniedException("You are not a member of this project");
        }
    }

    private ProjectMemberRole getRole(Long projectId, Long userId) {
        return projectMemberRepository.findByProject_IdAndUser_Id(projectId, userId)
                .map(pm -> pm.getRole())
                .orElse(null);
    }
}
