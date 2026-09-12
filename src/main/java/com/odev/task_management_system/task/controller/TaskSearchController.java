package com.odev.task_management_system.task.controller;

import com.odev.task_management_system.security.UserPrincipal;
import com.odev.task_management_system.task.dto.response.TaskPageResponse;
import com.odev.task_management_system.task.dto.response.TaskResponse;
import com.odev.task_management_system.task.entity.TaskPriority;
import com.odev.task_management_system.task.entity.TaskStatus;
import com.odev.task_management_system.task.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
public class TaskSearchController {
    private final TaskService taskService;

    @GetMapping
    public ResponseEntity<TaskPageResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) Long assignedTo,
            @RequestParam(required = false) Long projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDirection,
            @AuthenticationPrincipal UserPrincipal principal) {

        TaskPageResponse response = taskService.searchTasks(
                search, status, priority, assignedTo, projectId,
                principal.getUser().getId(), page, size, sortBy, sortDirection);

        return ResponseEntity.ok(response);
    }
}
