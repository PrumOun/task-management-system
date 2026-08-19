package com.odev.task_management_system.task;
import com.odev.task_management_system.project.entity.Project;
import com.odev.task_management_system.project.entity.ProjectMember;
import com.odev.task_management_system.project.entity.ProjectMemberRole;
import com.odev.task_management_system.project.repository.ProjectMemberRepository;
import com.odev.task_management_system.project.repository.ProjectRepository;
import com.odev.task_management_system.task.dto.request.TaskCreateRequest;
import com.odev.task_management_system.task.dto.request.TaskUpdateRequest;
import com.odev.task_management_system.task.dto.response.TaskResponse;
import com.odev.task_management_system.task.entity.Task;
import com.odev.task_management_system.task.entity.TaskAssignee;
import com.odev.task_management_system.task.entity.TaskPriority;
import com.odev.task_management_system.task.entity.TaskStatus;
import com.odev.task_management_system.task.repository.TaskAssigneeRepository;
import com.odev.task_management_system.task.repository.TaskRepository;
import com.odev.task_management_system.task.service.TaskService;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {
    @Mock private TaskRepository taskRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectMemberRepository projectMemberRepository;
    @Mock private UserRepository userRepository;
    @Mock private TaskAssigneeRepository taskAssigneeRepository;

    private TaskService taskService;

    private static final Long PROJECT_ID = 100L;
    private static final Long OWNER_ID = 1L;
    private static final Long MEMBER_ID = 2L;
    private static final Long VIEWER_ID = 3L;
    private static final Long OUTSIDER_ID = 999L;

    private Project project;
    private User owner;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(
                taskRepository, projectRepository, projectMemberRepository,
                userRepository, taskAssigneeRepository);

        owner = new User();
        owner.setId(OWNER_ID);
        owner.setUsername("mario");

        project = new Project();
        project.setId(PROJECT_ID);
        project.setName("Test Project");
        project.setOwner(owner);
    }

    private ProjectMember membership(Long userId, ProjectMemberRole role) {
        User user = new User();
        user.setId(userId);
        ProjectMember pm = new ProjectMember();
        pm.setUser(user);
        pm.setRole(role);
        return pm;
    }

    // ---------- createTask ----------

    @Test
    void createTask_byOwner_setsStatusTodo() {
        when(projectRepository.findByIdAndDeletedFalse(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(membership(OWNER_ID, ProjectMemberRole.OWNER)));
        when(userRepository.getReferenceById(OWNER_ID)).thenReturn(owner);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            t.setId(500L);
            return t;
        });
        when(taskAssigneeRepository.findAllByTask_Id(500L)).thenReturn(List.of());
        when(projectMemberRepository.findAllByProject_Id(PROJECT_ID)).thenReturn(List.of());

        TaskCreateRequest request = new TaskCreateRequest(
                "Fix login bug", "desc", TaskPriority.HIGH, null, null);

        TaskResponse response = taskService.createTask(PROJECT_ID, request, OWNER_ID);

        assertThat(response.status()).isEqualTo("TODO");
        assertThat(response.title()).isEqualTo("Fix login bug");
    }

    @Test
    void createTask_byViewer_throwsAccessDenied() {
        when(projectRepository.findByIdAndDeletedFalse(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, VIEWER_ID))
                .thenReturn(Optional.of(membership(VIEWER_ID, ProjectMemberRole.VIEWER)));

        TaskCreateRequest request = new TaskCreateRequest(
                "Fix login bug", "desc", TaskPriority.HIGH, null, null);

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, request, VIEWER_ID))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Viewers cannot");
    }

    @Test
    void createTask_notAProjectMember_throwsAccessDenied() {
        when(projectRepository.findByIdAndDeletedFalse(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, OUTSIDER_ID))
                .thenReturn(Optional.empty());

        TaskCreateRequest request = new TaskCreateRequest(
                "Fix login bug", "desc", TaskPriority.HIGH, null, null);

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, request, OUTSIDER_ID))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void createTask_assigneeNotProjectMember_throwsIllegalState() {

        when(projectRepository.findByIdAndDeletedFalse(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(membership(OWNER_ID, ProjectMemberRole.OWNER)));
        when(userRepository.getReferenceById(OWNER_ID)).thenReturn(owner);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            t.setId(500L);
            return t;
        });

        User outsider = new User();
        outsider.setId(OUTSIDER_ID);
        outsider.setDeleted(false);
        when(userRepository.findById(OUTSIDER_ID)).thenReturn(Optional.of(outsider));

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, OUTSIDER_ID))
                .thenReturn(false);

        TaskCreateRequest request = new TaskCreateRequest(
                "Fix login bug", "desc", TaskPriority.HIGH, null, List.of(OUTSIDER_ID));

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, request, OWNER_ID))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be a member");
    }

    // ---------- updateTask ----------

    @Test
    void updateTask_byMember_succeeds() {
        Task task = new Task();
        task.setId(500L);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
        task.setCreatedBy(owner);

        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(membership(MEMBER_ID, ProjectMemberRole.MEMBER)));
        when(taskRepository.findByIdAndDeletedFalse(500L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.findAllByTask_Id(500L)).thenReturn(List.of());
        when(projectMemberRepository.findAllByProject_Id(PROJECT_ID)).thenReturn(List.of());

        TaskUpdateRequest request = new TaskUpdateRequest(
                "Updated title", "desc", TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, null, null);

        TaskResponse response = taskService.updateTask(PROJECT_ID, 500L, request, MEMBER_ID);

        assertThat(response.status()).isEqualTo("IN_PROGRESS");
        assertThat(response.title()).isEqualTo("Updated title");
    }

    @Test
    void updateTask_byViewer_throwsAccessDenied() {
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, VIEWER_ID))
                .thenReturn(Optional.of(membership(VIEWER_ID, ProjectMemberRole.VIEWER)));

        TaskUpdateRequest request = new TaskUpdateRequest(
                "Updated title", "desc", TaskStatus.DONE, TaskPriority.LOW, null, null);

        assertThatThrownBy(() -> taskService.updateTask(PROJECT_ID, 500L, request, VIEWER_ID))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void updateTask_taskFromDifferentProject_throwsNotFound() {
        Project otherProject = new Project();
        otherProject.setId(999L);

        Task task = new Task();
        task.setId(500L);
        task.setProject(otherProject); // belongs to a different project than PROJECT_ID

        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(membership(OWNER_ID, ProjectMemberRole.OWNER)));
        when(taskRepository.findByIdAndDeletedFalse(500L)).thenReturn(Optional.of(task));

        TaskUpdateRequest request = new TaskUpdateRequest(
                "Updated title", "desc", TaskStatus.DONE, TaskPriority.LOW, null, null);

        assertThatThrownBy(() -> taskService.updateTask(PROJECT_ID, 500L, request, OWNER_ID))
                .isInstanceOf(EntityNotFoundException.class);
    }

    // ---------- deleteTask ----------

    @Test
    void deleteTask_byMember_throwsAccessDenied() {
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, MEMBER_ID))
                .thenReturn(Optional.of(membership(MEMBER_ID, ProjectMemberRole.MEMBER)));

        assertThatThrownBy(() -> taskService.deleteTask(PROJECT_ID, 500L, MEMBER_ID))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Only the project owner");
    }

    @Test
    void deleteTask_byOwner_setsDeletedTrue() {
        Task task = new Task();
        task.setId(500L);
        task.setProject(project);

        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(membership(OWNER_ID, ProjectMemberRole.OWNER)));
        when(taskRepository.findByIdAndDeletedFalse(500L)).thenReturn(Optional.of(task));

        taskService.deleteTask(PROJECT_ID, 500L, OWNER_ID);

        assertThat(task.isDeleted()).isTrue();
    }

    // ---------- getTask / role display ----------

    @Test
    void getTask_includesAssigneeRoles() {
        Task task = new Task();
        task.setId(500L);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.LOW);
        task.setCreatedBy(owner);

        User memberUser = new User();
        memberUser.setId(MEMBER_ID);
        memberUser.setUsername("john");

        TaskAssignee assignee = new TaskAssignee();
        assignee.setUser(memberUser);

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(true);   // ← add this: getTask() needs this for requireMembership
        when(taskRepository.findByIdAndDeletedFalse(500L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.findAllByTask_Id(500L)).thenReturn(List.of(assignee));
        when(projectMemberRepository.findAllByProject_Id(PROJECT_ID))
                .thenReturn(List.of(membership(MEMBER_ID, ProjectMemberRole.MEMBER)));

        TaskResponse response = taskService.getTask(PROJECT_ID, 500L, OWNER_ID);

        assertThat(response.assignees()).hasSize(1);
        assertThat(response.assignees().get(0).role()).isEqualTo("MEMBER");
        assertThat(response.assignees().get(0).username()).isEqualTo("john");
    }

    @Test
    void getTask_assigneeNoLongerAMember_showsUnknownRole() {
        Task task = new Task();
        task.setId(500L);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.LOW);
        task.setCreatedBy(owner);

        User removedUser = new User();
        removedUser.setId(OUTSIDER_ID);
        removedUser.setUsername("removed-guy");

        TaskAssignee assignee = new TaskAssignee();
        assignee.setUser(removedUser);

        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(500L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.findAllByTask_Id(500L)).thenReturn(List.of(assignee));
        when(projectMemberRepository.findAllByProject_Id(PROJECT_ID))
                .thenReturn(List.of(membership(MEMBER_ID, ProjectMemberRole.MEMBER)));

        TaskResponse response = taskService.getTask(PROJECT_ID, 500L, OWNER_ID);

        assertThat(response.assignees().get(0).role()).isEqualTo("UNKNOWN");
    }
    @Test
    void createTask_assigneeIsDeletedUser_throwsIllegalState() {
        when(projectRepository.findByIdAndDeletedFalse(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(membership(OWNER_ID, ProjectMemberRole.OWNER)));
        when(userRepository.getReferenceById(OWNER_ID)).thenReturn(owner);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            t.setId(500L);
            return t;
        });

        User deletedUser = new User();
        deletedUser.setId(MEMBER_ID);
        deletedUser.setDeleted(true);
        when(userRepository.findById(MEMBER_ID)).thenReturn(Optional.of(deletedUser));

        TaskCreateRequest request = new TaskCreateRequest(
                "Fix login bug", "desc", TaskPriority.HIGH, null, List.of(MEMBER_ID));

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, request, OWNER_ID))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no longer active");
    }

    @Test
    void createTask_assigneeDoesNotExist_throwsNotFound() {
        when(projectRepository.findByIdAndDeletedFalse(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(membership(OWNER_ID, ProjectMemberRole.OWNER)));
        when(userRepository.getReferenceById(OWNER_ID)).thenReturn(owner);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            t.setId(500L);
            return t;
        });
        when(userRepository.findById(OUTSIDER_ID)).thenReturn(Optional.empty());

        TaskCreateRequest request = new TaskCreateRequest(
                "Fix login bug", "desc", TaskPriority.HIGH, null, List.of(OUTSIDER_ID));

        assertThatThrownBy(() -> taskService.createTask(PROJECT_ID, request, OWNER_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    void createTask_projectDoesNotExist_throwsNotFound() {
        when(projectRepository.findByIdAndDeletedFalse(777L)).thenReturn(Optional.empty());

        TaskCreateRequest request = new TaskCreateRequest(
                "Fix login bug", "desc", TaskPriority.HIGH, null, null);

        assertThatThrownBy(() -> taskService.createTask(777L, request, OWNER_ID))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void updateTask_changesPriority() {
        Task task = new Task();
        task.setId(500L);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.LOW);
        task.setCreatedBy(owner);

        when(projectMemberRepository.findByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(Optional.of(membership(OWNER_ID, ProjectMemberRole.OWNER)));
        when(taskRepository.findByIdAndDeletedFalse(500L)).thenReturn(Optional.of(task));
        when(taskAssigneeRepository.findAllByTask_Id(500L)).thenReturn(List.of());
        when(projectMemberRepository.findAllByProject_Id(PROJECT_ID)).thenReturn(List.of());

        TaskUpdateRequest request = new TaskUpdateRequest(
                "title", "desc", TaskStatus.TODO, TaskPriority.URGENT, null, null);

        TaskResponse response = taskService.updateTask(PROJECT_ID, 500L, request, OWNER_ID);

        assertThat(response.priority()).isEqualTo("URGENT");
    }

    @Test
    void getTask_afterSoftDelete_throwsNotFound() {
        // findByIdAndDeletedFalse correctly returns empty once deleted=true
        when(projectMemberRepository.existsByProject_IdAndUser_Id(PROJECT_ID, OWNER_ID))
                .thenReturn(true);
        when(taskRepository.findByIdAndDeletedFalse(500L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTask(PROJECT_ID, 500L, OWNER_ID))
                .isInstanceOf(EntityNotFoundException.class);
    }
}
