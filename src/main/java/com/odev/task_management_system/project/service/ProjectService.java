package com.odev.task_management_system.project.service;

import com.odev.task_management_system.auth.exception.DuplicateResourceException;
import com.odev.task_management_system.project.dto.request.AddProjectMemberRequest;
import com.odev.task_management_system.project.dto.request.ProjectCreateRequest;
import com.odev.task_management_system.project.dto.request.ProjectUpdateRequest;
import com.odev.task_management_system.project.dto.response.ProjectMemberResponse;
import com.odev.task_management_system.project.dto.response.ProjectMemberSummaryResponse;
import com.odev.task_management_system.project.dto.response.ProjectResponse;
import com.odev.task_management_system.project.entity.Project;
import com.odev.task_management_system.project.entity.ProjectMember;
import com.odev.task_management_system.project.entity.ProjectMemberRole;
import com.odev.task_management_system.project.repository.ProjectMemberRepository;
import com.odev.task_management_system.project.repository.ProjectRepository;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final ProjectCacheService projectCacheService;

    @Transactional
    public ProjectResponse createProject(ProjectCreateRequest request, Long currentUserId) {
        User owner = userRepository.getReferenceById(currentUserId);

        Project project = new Project();
        project.setName(request.name());
        project.setDescription(request.description());
        project.setOwner(owner);

        Project savedProject = projectRepository.save(project);

        ProjectMember ownerMembership = new ProjectMember();
        ownerMembership.setProject(savedProject);
        ownerMembership.setUser(owner);
        ownerMembership.setRole(ProjectMemberRole.OWNER);
        projectMemberRepository.save(ownerMembership);
        return ProjectResponse.from(savedProject);
    }

    @Transactional
    public ProjectMemberResponse addMember(Long projectId, AddProjectMemberRequest request, Long currentUserId) {
        Project project = findExistingProject(projectId);
        requireOwnership(project, currentUserId);

        if (request.userId().equals(project.getOwner().getId())) {
            throw new IllegalStateException("The project owner cannot be added as a regular member");
        }

        User userToAdd = userRepository.findById(request.userId())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + request.userId()));

        if (projectMemberRepository.existsByProject_IdAndUser_Id(projectId, request.userId())) {
            throw new DuplicateResourceException("User is already a member of this project");
        }

        ProjectMember member = new ProjectMember();
        member.setProject(project);
        member.setUser(userToAdd);
        member.setRole(request.role());

        ProjectMember saved = projectMemberRepository.save(member);
        return ProjectMemberResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects(Long currentUserId) {
        List<Project> projects = projectRepository.findAllByOwner_IdAndDeletedFalse(currentUserId);
        return projects.stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberSummaryResponse> listMembers(Long projectId, Long currentUserId){
        Project project = findExistingProject(projectId);
        requireMembership(project, currentUserId);

        return projectMemberRepository.findAllByProject_Id(projectId)
                .stream()
                .map(ProjectMemberSummaryResponse::from)
                .toList();
    }

    @Transactional
    public void removeMember(Long projectId, Long userIdToRemove, Long currentUserId){
        Project project = findExistingProject(projectId);
        requireOwnership(project, currentUserId);

        ProjectMember membership = projectMemberRepository.findByProject_IdAndUser_Id(projectId, userIdToRemove)
                .orElseThrow(() -> new EntityNotFoundException("User " + userIdToRemove + " is not a member of this project"));

        if(membership.getRole() == ProjectMemberRole.OWNER){
            throw new IllegalStateException("Cannot remove the project owner. Transfer ownership first.");
        }

        projectMemberRepository.delete(membership);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProject(Long id, Long currentUserId){
        Project project = findExistingProject(id);
        requireOwnership(project, currentUserId);
        return projectCacheService.getCachedProject(id);
    }

    @Transactional
    public ProjectResponse updateProject(Long id, ProjectUpdateRequest request, Long currentUserId) {
        Project project = findExistingProject(id);
        requireOwnership(project, currentUserId);

        project.setName(request.name());
        project.setDescription(request.description());

        projectCacheService.evictProject(id); // Evict the cache for this project
        return ProjectResponse.from(project);
    }

    @Transactional
    public void deleteProject(Long id, Long currentUserId) {
        Project project = findExistingProject(id);
        requireOwnership(project, currentUserId);

        project.setDeleted(true);
        projectCacheService.evictProject(id);
    }

    private Project findExistingProject(Long id) {
        return projectRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException("Project not found " + id));
    }

    private void requireOwnership(Project project, Long currentUserId) {
        if (!project.getOwner().getId().equals(currentUserId)) {
            throw new AccessDeniedException("You are not the owner of this project");
        }
    }

    private void requireMembership(Project project, Long currentUserId) {
        boolean isMember = projectMemberRepository.existsByProject_IdAndUser_Id(project.getId(), currentUserId);
        if (!isMember) {
            throw new AccessDeniedException("You are not a member of this project");
        }
    }

}
