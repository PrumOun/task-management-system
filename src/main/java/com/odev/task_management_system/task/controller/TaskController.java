package com.odev.task_management_system.task.controller;

import com.odev.task_management_system.security.UserPrincipal;
import com.odev.task_management_system.task.dto.request.TaskCreateRequest;
import com.odev.task_management_system.task.dto.request.TaskUpdateRequest;
import com.odev.task_management_system.task.dto.response.TaskResponse;
import com.odev.task_management_system.task.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/projects/{projectId}/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService taskService;

    @PostMapping
    public ResponseEntity<TaskResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody TaskCreateRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {

        TaskResponse response = taskService.createTask(projectId, request, principal.getUser().getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> update(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {

        return ResponseEntity.ok(taskService.updateTask(projectId, taskId, request, principal.getUser().getId()));
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> getAll(
            @PathVariable Long projectId,
            @AuthenticationPrincipal UserPrincipal principal) {

        return ResponseEntity.ok(taskService.getAllTasks(projectId, principal.getUser().getId()));
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<TaskResponse> getOne(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal UserPrincipal principal) {

        return ResponseEntity.ok(taskService.getTask(projectId, taskId, principal.getUser().getId()));
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal UserPrincipal principal) {

        taskService.deleteTask(projectId, taskId, principal.getUser().getId());
        return ResponseEntity.noContent().build();
    }
}
