package com.odev.task_management_system.task.service;

import com.odev.task_management_system.task.entity.Task;
import com.odev.task_management_system.task.entity.TaskAssignee;
import com.odev.task_management_system.task.entity.TaskPriority;
import com.odev.task_management_system.task.entity.TaskStatus;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class TaskSpecification {
    public static Specification<Task> build(
            String search, TaskStatus status, TaskPriority priority,
            Long assigneeId, Long projectId, List<Long> accessibleProjectIds) {

        List<Specification<Task>> specs = new ArrayList<>();
        specs.add(notDeleted());
        specs.add(projectIn(accessibleProjectIds));
        addIfPresent(specs, titleContains(search));
        addIfPresent(specs, hasStatus(status));
        addIfPresent(specs, hasPriority(priority));
        addIfPresent(specs, hasAssignee(assigneeId));
        addIfPresent(specs, belongsToProject(projectId));

        return specs.stream().reduce(Specification::and).orElse(null);
    }

    private static void addIfPresent(List<Specification<Task>> list, Specification<Task> spec) {
        if (spec != null) list.add(spec);
    }

    private static Specification<Task> notDeleted() {
        return (root, query, cb) -> cb.isFalse(root.get("deleted"));
    }

    private static Specification<Task> projectIn(List<Long> projectIds) {
        return (root, query, cb) -> root.get("project").get("id").in(projectIds);
    }

    private static Specification<Task> belongsToProject(Long projectId) {
        if (projectId == null) return null;
        return (root, query, cb) -> cb.equal(root.get("project").get("id"), projectId);
    }

    private static Specification<Task> titleContains(String search) {
        if (search == null || search.isBlank()) return null;
        return (root, query, cb) ->
                cb.like(cb.lower(root.get("title")), "%" + search.toLowerCase() + "%");
    }

    private static Specification<Task> hasStatus(TaskStatus status) {
        if (status == null) return null;
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    private static Specification<Task> hasPriority(TaskPriority priority) {
        if (priority == null) return null;
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    private static Specification<Task> hasAssignee(Long assigneeId) {
        if (assigneeId == null) return null;
        return (root, query, cb) -> {
            query.distinct(true);
            Join<Task, TaskAssignee> join = root.join("assignees");
            return cb.equal(join.get("user").get("id"), assigneeId);
        };
    }
}
