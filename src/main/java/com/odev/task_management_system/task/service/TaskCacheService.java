package com.odev.task_management_system.task.service;

import com.odev.task_management_system.project.entity.ProjectMember;
import com.odev.task_management_system.project.entity.ProjectMemberRole;
import com.odev.task_management_system.project.repository.ProjectMemberRepository;
import com.odev.task_management_system.task.dto.response.TaskAssigneeResponse;
import com.odev.task_management_system.task.dto.response.TaskResponse;
import com.odev.task_management_system.task.entity.Task;
import com.odev.task_management_system.task.repository.TaskAssigneeRepository;
import com.odev.task_management_system.task.repository.TaskRepository;
import com.odev.task_management_system.user.dto.UserSummaryResponse;
import com.odev.task_management_system.user.entity.User;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;

import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskCacheService {
    private final TaskRepository taskRepository;
    private final TaskAssigneeRepository taskAssigneeRepository;
    private final ProjectMemberRepository projectMemberRepository;

    @Cacheable(cacheNames = "tasks", key = "#taskId")
    @Transactional(readOnly = true)
    public TaskResponse getCachedTask(Long taskId) {
        Task task = taskRepository.findByIdAndDeletedFalse(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Task not found: " + taskId));

        Long projectId = task.getProject().getId();
        Map<Long, ProjectMemberRole> roleByUserId = projectMemberRepository.findAllByProject_Id(projectId)
                .stream()
                .collect(Collectors.toMap(pm -> pm.getUser().getId(), ProjectMember::getRole));

        var assignees = taskAssigneeRepository.findAllByTask_Id(taskId)
                .stream()
                .map(ta -> {
                    User u = ta.getUser();
                    ProjectMemberRole role = roleByUserId.get(u.getId());
                    return new TaskAssigneeResponse(u.getId(), u.getUsername(), role != null ? role.name() : "UNKNOWN");
                })
                .toList();

        return new TaskResponse(
                task.getId(), task.getTitle(), task.getDescription(),
                task.getStatus().name(), task.getPriority().name(), task.getDueDate(),
                projectId,
                UserSummaryResponse.from(task.getCreatedBy()),
                assignees,
                task.getCreatedAt(), task.getUpdatedAt()
        );
    }

    @CacheEvict(cacheNames = "tasks", key = "#taskId")
    public void evictTask(Long taskId) {
        // body intentionally empty — the annotation does the work
    }
}
