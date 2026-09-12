package com.odev.task_management_system.task;

import com.odev.task_management_system.config.JpaAuditingConfig;
import com.odev.task_management_system.project.entity.Project;
import com.odev.task_management_system.project.repository.ProjectRepository;
import com.odev.task_management_system.task.entity.Task;
import com.odev.task_management_system.task.entity.TaskPriority;
import com.odev.task_management_system.task.entity.TaskStatus;
import com.odev.task_management_system.task.repository.TaskRepository;
import com.odev.task_management_system.task.service.TaskSpecification;
import com.odev.task_management_system.user.entity.Role;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
class TaskSpecificationTest {

    @Autowired private TaskRepository taskRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private UserRepository userRepository;

    @Test
    void build_filtersByStatusAndPriority_withinAccessibleProjects() {
        User owner = new User();
        owner.setUsername("spec-test-owner");
        owner.setEmail("spec-owner@test.com");
        owner.setPassword("hash");
        owner.setFullName("Owner");
        owner.setRole(Role.USER);
        owner = userRepository.save(owner);

        Project project = new Project();
        project.setName("Spec Test Project");
        project.setOwner(owner);
        project = projectRepository.save(project);

        Task matching = buildTask(project, owner, "Fix login bug", TaskStatus.IN_PROGRESS, TaskPriority.HIGH);
        Task wrongStatus = buildTask(project, owner, "Design homepage", TaskStatus.TODO, TaskPriority.HIGH);
        Task wrongPriority = buildTask(project, owner, "Login page CSS", TaskStatus.IN_PROGRESS, TaskPriority.LOW);
        taskRepository.saveAll(List.of(matching, wrongStatus, wrongPriority));

        Specification<Task> spec = TaskSpecification.build(
                null, TaskStatus.IN_PROGRESS, TaskPriority.HIGH, null, null, List.of(project.getId()));

        Page<Task> result = taskRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getTitle()).isEqualTo("Fix login bug");
    }

    @Test
    void build_excludesTasksOutsideAccessibleProjects() {
        User owner = new User();
        owner.setUsername("spec-test-owner2");
        owner.setEmail("spec-owner2@test.com");
        owner.setPassword("hash");
        owner.setFullName("Owner2");
        owner.setRole(Role.USER);
        owner = userRepository.save(owner);

        Project accessible = new Project();
        accessible.setName("Accessible");
        accessible.setOwner(owner);
        accessible = projectRepository.save(accessible);

        Project inaccessible = new Project();
        inaccessible.setName("Inaccessible");
        inaccessible.setOwner(owner);
        inaccessible = projectRepository.save(inaccessible);

        taskRepository.save(buildTask(accessible, owner, "Visible task", TaskStatus.TODO, TaskPriority.LOW));
        taskRepository.save(buildTask(inaccessible, owner, "Hidden task", TaskStatus.TODO, TaskPriority.LOW));

        Specification<Task> spec = TaskSpecification.build(
                null, null, null, null, null, List.of(accessible.getId()));

        Page<Task> result = taskRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(Task::getTitle).containsExactly("Visible task");
    }

    @Test
    void build_excludesSoftDeletedTasks() {
        User owner = new User();
        owner.setUsername("spec-test-owner3");
        owner.setEmail("spec-owner3@test.com");
        owner.setPassword("hash");
        owner.setFullName("Owner3");
        owner.setRole(Role.USER);
        owner = userRepository.save(owner);

        Project project = new Project();
        project.setName("Delete Test Project");
        project.setOwner(owner);
        project = projectRepository.save(project);

        Task deleted = buildTask(project, owner, "Deleted task", TaskStatus.TODO, TaskPriority.LOW);
        deleted.setDeleted(true);
        taskRepository.save(deleted);

        Specification<Task> spec = TaskSpecification.build(
                null, null, null, null, null, List.of(project.getId()));

        Page<Task> result = taskRepository.findAll(spec, PageRequest.of(0, 10));

        assertThat(result.getContent()).isEmpty();
    }

    private Task buildTask(Project project, User creator, String title, TaskStatus status, TaskPriority priority) {
        Task task = new Task();
        task.setTitle(title);
        task.setStatus(status);
        task.setPriority(priority);
        task.setProject(project);
        task.setCreatedBy(creator);
        return task;
    }
}
