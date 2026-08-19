package com.odev.task_management_system.project;

import com.odev.task_management_system.auth.exception.DuplicateResourceException;
import com.odev.task_management_system.project.dto.request.AddProjectMemberRequest;
import com.odev.task_management_system.project.dto.request.ProjectUpdateRequest;
import com.odev.task_management_system.project.entity.Project;
import com.odev.task_management_system.project.entity.ProjectMember;
import com.odev.task_management_system.project.entity.ProjectMemberRole;
import com.odev.task_management_system.project.repository.ProjectMemberRepository;
import com.odev.task_management_system.project.repository.ProjectRepository;
import com.odev.task_management_system.project.service.ProjectService;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ProjectServiceTest {
    @Mock private ProjectRepository projectRepository;
    @Mock private ProjectMemberRepository projectMemberRepository;
    @Mock private UserRepository userRepository;

    private ProjectService projectService;

    private User owner;
    private User otherUser;
    private Project project;

    @BeforeEach
    void setUp() {
        projectService = new ProjectService(projectRepository,projectMemberRepository, userRepository);

        owner = new User();
        owner.setId(1L);
        owner.setUsername("mario");

        otherUser = new User();
        otherUser.setId(2L);
        otherUser.setUsername("john");

        project = new Project();
        project.setId(100L);
        project.setName("Test Project");
        project.setOwner(owner);
    }

    // ---------- Project rules ----------

    @Test
    void updateProject_deletedProject_throwsNotFound() {
        // findByIdAndDeletedFalse correctly returns empty for a soft-deleted project
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.empty());

        ProjectUpdateRequest request = new ProjectUpdateRequest("New name", "desc");

        assertThatThrownBy(() -> projectService.updateProject(100L, request, 1L))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void updateProject_byNonOwner_throwsAccessDenied() {
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(project));

        ProjectUpdateRequest request = new ProjectUpdateRequest("New name", "desc");

        assertThatThrownBy(() -> projectService.updateProject(100L, request, otherUser.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void deleteProject_byNonOwner_throwsAccessDenied() {
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> projectService.deleteProject(100L, otherUser.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void deleteProject_byOwner_setsDeletedTrue() {
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(project));

        projectService.deleteProject(100L, owner.getId());

        assertThat(project.isDeleted()).isTrue();
    }

    // ---------- Membership rules ----------

    @Test
    void addMember_userDoesNotExist_throwsNotFound() {
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(project));
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        AddProjectMemberRequest request = new AddProjectMemberRequest(999L, ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectService.addMember(100L, request, owner.getId()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void addMember_projectDeleted_throwsNotFound() {
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.empty());

        AddProjectMemberRequest request = new AddProjectMemberRequest(2L, ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectService.addMember(100L, request, owner.getId()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void addMember_duplicateUser_throwsDuplicateResource() {
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(project));
        when(userRepository.findById(2L)).thenReturn(Optional.of(otherUser));
        when(projectMemberRepository.existsByProject_IdAndUser_Id(100L, 2L)).thenReturn(true);

        AddProjectMemberRequest request = new AddProjectMemberRequest(2L, ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectService.addMember(100L, request, owner.getId()))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void addMember_ownerAsMember_throwsIllegalState() {
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(project));

        // owner.getId() == project.getOwner().getId() -> should reject before even checking userRepository
        AddProjectMemberRequest request = new AddProjectMemberRequest(owner.getId(), ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectService.addMember(100L, request, owner.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("owner cannot be added");
    }

    @Test
    void addMember_byNonOwner_throwsAccessDenied() {
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(project));

        AddProjectMemberRequest request = new AddProjectMemberRequest(2L, ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectService.addMember(100L, request, otherUser.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void removeMember_ownerRole_throwsIllegalState() {
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(project));

        ProjectMember ownerMembership = new ProjectMember();
        ownerMembership.setUser(owner);
        ownerMembership.setRole(ProjectMemberRole.OWNER);

        when(projectMemberRepository.findByProject_IdAndUser_Id(100L, owner.getId()))
                .thenReturn(Optional.of(ownerMembership));

        assertThatThrownBy(() -> projectService.removeMember(100L, owner.getId(), owner.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot remove the project owner");
    }

    @Test
    void removeMember_byNonOwner_throwsAccessDenied() {
        when(projectRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> projectService.removeMember(100L, 3L, otherUser.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }
}
