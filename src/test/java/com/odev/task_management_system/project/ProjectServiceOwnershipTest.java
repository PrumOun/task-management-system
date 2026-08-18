package com.odev.task_management_system.project;

import com.odev.task_management_system.project.dto.request.ProjectUpdateRequest;
import com.odev.task_management_system.project.entity.Project;
import com.odev.task_management_system.project.repository.ProjectMemberRepository;
import com.odev.task_management_system.project.repository.ProjectRepository;
import com.odev.task_management_system.project.service.ProjectService;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ProjectServiceOwnershipTest {
    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    private ProjectService projectService;

    @BeforeEach
    void setUp() {
        projectService = new ProjectService(projectRepository, projectMemberRepository, userRepository);
    }

    @Test
    void updateProject_byNonOwner_throwsAccessDenied() {
        User userA = new User();
        userA.setId(1L);

        Project project = new Project();
        project.setId(1L);
        project.setOwner(userA);

        when(projectRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(project));

        Long userBId = 2L;
        ProjectUpdateRequest request = new ProjectUpdateRequest("New name", "New description");

        assertThatThrownBy(() -> projectService.updateProject(1L, request, userBId))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You are not the owner of this project");
    }

    @Test
    void updateProject_byOwner_succeeds() {
        User userA = new User();
        userA.setId(1L);

        Project project = new Project();
        project.setId(1L);
        project.setOwner(userA);
        project.setName("Old name");

        when(projectRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(project));

        ProjectUpdateRequest request = new ProjectUpdateRequest("New name", "New description");

        var response = projectService.updateProject(1L, request, 1L); // cùng id với owner

        org.assertj.core.api.Assertions.assertThat(response.name()).isEqualTo("New name");
    }
}
