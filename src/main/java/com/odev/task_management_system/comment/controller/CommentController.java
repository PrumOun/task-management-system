package com.odev.task_management_system.comment.controller;

import com.odev.task_management_system.comment.dto.request.CommentCreateRequest;
import com.odev.task_management_system.comment.dto.response.CommentResponse;
import com.odev.task_management_system.comment.service.CommentService;
import com.odev.task_management_system.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/projects/{projectId}/tasks/{taskId}/comments")
@RequiredArgsConstructor
public class CommentController {
    private final CommentService commentService;

    @PostMapping
    public ResponseEntity<CommentResponse> create(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody CommentCreateRequest request,
            @AuthenticationPrincipal UserPrincipal principal
            ){
        CommentResponse response = commentService.createComment(projectId, taskId, request, principal.getUser().getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<CommentResponse>> list(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @AuthenticationPrincipal UserPrincipal principal
    ){
        List<CommentResponse> responses = commentService.listComments(projectId, taskId, principal.getUser().getId());
        return ResponseEntity.ok(responses);
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long projectId, @PathVariable Long taskId, @PathVariable Long commentId,
            @AuthenticationPrincipal UserPrincipal principal) {

        commentService.deleteComment(projectId, taskId, commentId, principal.getUser().getId());
        return ResponseEntity.noContent().build();
    }
}
