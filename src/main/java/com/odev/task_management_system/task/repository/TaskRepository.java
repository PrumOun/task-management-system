package com.odev.task_management_system.task.repository;

import com.odev.task_management_system.task.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {
    Optional<Task> findByIdAndDeletedFalse(Long id);

    List<Task> findAllByProject_IdAndDeletedFalse(Long projectId);
}
