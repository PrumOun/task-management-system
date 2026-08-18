package com.odev.task_management_system.project.controller;

import com.odev.task_management_system.project.dto.request.AddProjectMemberRequest;
import com.odev.task_management_system.project.dto.request.ProjectCreateRequest;
import com.odev.task_management_system.project.dto.request.ProjectUpdateRequest;
import com.odev.task_management_system.project.dto.response.ProjectMemberResponse;
import com.odev.task_management_system.project.dto.response.ProjectMemberSummaryResponse;
import com.odev.task_management_system.project.dto.response.ProjectResponse;
import com.odev.task_management_system.project.service.ProjectService;
import com.odev.task_management_system.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService projectService;

    @PostMapping
    public ResponseEntity<ProjectResponse> create(
            @Valid @RequestBody ProjectCreateRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ){
        ProjectResponse response = projectService.createProject(request, principal.getUser().getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<ProjectMemberResponse> addMember(
            @PathVariable Long id,
            @Valid @RequestBody AddProjectMemberRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ){
        ProjectMemberResponse response = projectService.addMember(id, request, principal.getUser().getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<List<ProjectMemberSummaryResponse>> listmembers(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {

        List<ProjectMemberSummaryResponse> response = projectService.listMembers(id, principal.getUser().getId());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<Void> removeMember(
            @PathVariable Long id,
            @PathVariable Long userId,
            @AuthenticationPrincipal UserPrincipal principal) {

        projectService.removeMember(id, userId, principal.getUser().getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getAll(
            @AuthenticationPrincipal UserPrincipal principal
    ){
        List<ProjectResponse> responses = projectService.getAllProjects(principal.getUser().getId());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getOne(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ProjectResponse response = projectService.getProject(id, principal.getUser().getId());
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("@projectSecurity.isOwner(#id, authentication.principal.user.id)")
    @PutMapping("/{id}")
    public ResponseEntity<ProjectResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ProjectUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ProjectResponse response = projectService.updateProject(id, request, principal.getUser().getId());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        projectService.deleteProject(id, principal.getUser().getId());
        return ResponseEntity.noContent().build();
    }
}
