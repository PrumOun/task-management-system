package com.odev.task_management_system.task.service;

import com.odev.task_management_system.email.EmailService;
import com.odev.task_management_system.email.TaskAssignedEmailData;
import com.odev.task_management_system.project.entity.Project;
import com.odev.task_management_system.project.entity.ProjectMember;
import com.odev.task_management_system.project.entity.ProjectMemberRole;
import com.odev.task_management_system.project.repository.ProjectMemberRepository;
import com.odev.task_management_system.project.repository.ProjectRepository;
import com.odev.task_management_system.task.dto.request.TaskCreateRequest;
import com.odev.task_management_system.task.dto.request.TaskUpdateRequest;
import com.odev.task_management_system.task.dto.response.TaskAssigneeResponse;
import com.odev.task_management_system.task.dto.response.TaskPageResponse;
import com.odev.task_management_system.task.dto.response.TaskResponse;
import com.odev.task_management_system.task.entity.Task;
import com.odev.task_management_system.task.entity.TaskAssignee;
import com.odev.task_management_system.task.entity.TaskPriority;
import com.odev.task_management_system.task.entity.TaskStatus;
import com.odev.task_management_system.task.repository.TaskAssigneeRepository;
import com.odev.task_management_system.task.repository.TaskRepository;
import com.odev.task_management_system.user.dto.UserSummaryResponse;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.toMap;

@Service
@RequiredArgsConstructor
public class TaskService {
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final TaskAssigneeRepository taskAssigneeRepository;
    private final TaskCacheService taskCacheService;
    private final EmailService emailService;

    @Transactional
    public TaskResponse createTask(Long projectId, TaskCreateRequest request, Long currentUserId){
        Project project = findExistingProject(projectId);
        requireEditPermission(projectId, currentUserId);

        Task task = new Task();
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setStatus(TaskStatus.TODO);
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());
        task.setProject(project);
        task.setCreatedBy(userRepository.getReferenceById(currentUserId));

        Task saved = taskRepository.save(task);

        assignUsers(projectId, saved, request.assigneeUserIds(), Set.of());

        return toResponse(saved);
    }

    @Transactional
    public TaskResponse updateTask(Long projectId, Long taskId, TaskUpdateRequest request, Long currentUserId){
        requireEditPermission(projectId, currentUserId);
        Task task = findExistingTask(projectId, taskId);

        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());
        if (request.status() != null) {
            task.setStatus(request.status());
        }

        List<TaskAssignee> existingAssignees = taskAssigneeRepository.findAllByTask_Id(taskId);
        Set<Long> previousAssigneeIds = existingAssignees.stream()
                .map(ta -> ta.getUser().getId())
                .collect(Collectors.toSet());

        Set<Long> newAssigneeIds = request.assigneeUserIds() != null
                ? new HashSet<>(request.assigneeUserIds())
                : Set.of();

        // remove only those no longer assigned
        List<TaskAssignee> toRemove = existingAssignees.stream()
                .filter(ta -> !newAssigneeIds.contains(ta.getUser().getId()))
                .toList();
        taskAssigneeRepository.deleteAll(toRemove);

        // add only those genuinely new
        List<Long> toAdd = newAssigneeIds.stream()
                .filter(id -> !previousAssigneeIds.contains(id))
                .toList();
        assignUsers(projectId, task, toAdd, previousAssigneeIds);

        // replace assignees entirely with the new list
        //taskAssigneeRepository.deleteAll(taskAssigneeRepository.findAllByTask_Id(taskId));
        //assignUsers(projectId, task, request.assigneeUserIds(), previousAssigneeIds);

        TaskResponse response = toResponse(task);
        taskCacheService.evictTask(taskId);
        return response;
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(Long projectId, Long taskId, Long currentUserId) {
        requireMembership(projectId, currentUserId);
        return taskCacheService.getCachedTask(taskId);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks(Long projectId, Long currentUserId) {
        findExistingProject(projectId);
        requireMembership(projectId, currentUserId);

        List<Task> tasks = taskRepository.findAllByProject_IdAndDeletedFalse(projectId);
        return tasks.stream().map(this::toResponse).toList();
    }

    @Transactional
    public void deleteTask(Long projectId, Long taskId, Long currentUserId) {
        requireOwner(projectId, currentUserId);
        Task task = findExistingTask(projectId, taskId);
        task.setDeleted(true);
        taskCacheService.evictTask(taskId);
    }

    private Project findExistingProject(Long projectId) {
        return projectRepository.findByIdAndDeletedFalse(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Project not found: " + projectId));
    }

    private void requireEditPermission(Long projectId, Long currentUserId) {
        ProjectMemberRole role = projectMemberRepository.findByProject_IdAndUser_Id(projectId, currentUserId)
                .map(pm -> pm.getRole())
                .orElseThrow(() -> new AccessDeniedException("You are not a member of this project"));

        if (role == ProjectMemberRole.VIEWER) {
            throw new AccessDeniedException("Viewers cannot create or edit tasks");
        }
    }

    private User resolveValidAssignee(Long projectId, Long assigneeUserId) {
        boolean isMember = projectMemberRepository.existsByProject_IdAndUser_Id(projectId, assigneeUserId);
        if (!isMember) {
            throw new IllegalStateException("Assignee must be a member of this project");
        }
        return userRepository.getReferenceById(assigneeUserId);
    }

    private void assignUsers(Long projectId, Task task, List<Long> userIds, Set<Long> alreadyAssignedUserIds) {
        if (userIds == null) return;

        for (Long userId : userIds) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));

            if (user.isDeleted()) {
                throw new IllegalStateException("User " + userId + " is no longer active and cannot be assigned");
            }

            boolean isMember = projectMemberRepository.existsByProject_IdAndUser_Id(projectId, userId);
            if (!isMember) {
                throw new IllegalStateException(
                        "Assignee " + userId + " must be a member of this project");
            }

            TaskAssignee assignee = new TaskAssignee();
            assignee.setTask(task);
            assignee.setUser(user);
            taskAssigneeRepository.save(assignee);

            if (!alreadyAssignedUserIds.contains(userId)) {
                // Resolve everything needed from the lazy proxy HERE, synchronously,
                // while the original Hibernate session is still open on this thread.
                TaskAssignedEmailData emailData = new TaskAssignedEmailData(
                        task.getTitle(),
                        task.getProject().getName(), // safe here — still inside the active session
                        task.getPriority().name(),
                        task.getDueDate()
                );
                emailService.sendTaskAssignedEmail(user.getEmail(), user.getFullName(), emailData);
            }
        }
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

    private void requireOwner(Long projectId, Long currentUserId) {
        ProjectMemberRole role = projectMemberRepository.findByProject_IdAndUser_Id(projectId, currentUserId)
                .map(pm -> pm.getRole())
                .orElseThrow(() -> new AccessDeniedException("You are not a member of this project"));

        if (role != ProjectMemberRole.OWNER) {
            throw new AccessDeniedException("Only the project owner can delete tasks");
        }
    }

    private TaskResponse toResponse(Task task) {
        Long projectId = task.getProject().getId();

        Map<Long, ProjectMemberRole> memberRole = projectMemberRepository.findAllByProject_Id(projectId)
                .stream()
                .collect(toMap(pm -> pm.getUser().getId(), ProjectMember::getRole));

        List<TaskAssigneeResponse> assignees = taskAssigneeRepository.findAllByTask_Id(task.getId())
                .stream()
                .map(ta -> {
                    User user = ta.getUser();
                    ProjectMemberRole role = memberRole.get(user.getId());
                    return new TaskAssigneeResponse(
                            user.getId(),
                            user.getUsername(),
                            role != null ? role.name() : "UNKNOWN"
                    );
                })
                .toList();

        return new TaskResponse(
                task.getId(), task.getTitle(), task.getDescription(),
                task.getStatus().name(), task.getPriority().name(), task.getDueDate(),
                task.getProject().getId(),
                UserSummaryResponse.from(task.getCreatedBy()),
                assignees,
                task.getCreatedAt(), task.getUpdatedAt()
        );
    }

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "dueDate", "priority", "title", "status");

    private Pageable buildPageable(int page, int size, String sortBy, String sortDirection) {
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sort field: '" + sortBy + "'. Allowed: " + ALLOWED_SORT_FIELDS);
        }

        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDirection)
                ? Sort.Direction.DESC : Sort.Direction.ASC;

        return PageRequest.of(safePage, safeSize, Sort.by(direction, sortBy));
    }

    @Transactional(readOnly = true)
    public TaskPageResponse searchTasks(
            String search, TaskStatus status, TaskPriority priority,
            Long assignedTo, Long projectId, Long currentUserId,
            int page, int size, String sortBy, String sortDirection) {

        List<Long> accessibleProjectIds = projectMemberRepository.findProjectIdsByUserId(currentUserId);

        if (accessibleProjectIds.isEmpty()) {
            return TaskPageResponse.from(Page.empty());
        }

        if (projectId != null && !accessibleProjectIds.contains(projectId)) {
            throw new AccessDeniedException("You are not a member of this project");
        }

        Specification<Task> spec = TaskSpecification.build(
                search, status, priority, assignedTo, projectId, accessibleProjectIds);

        Pageable pageable = buildPageable(page, size, sortBy, sortDirection);

        Page<TaskResponse> resultPage = taskRepository.findAll(spec, pageable).map(this::toResponse);
        return TaskPageResponse.from(resultPage);
    }
}
