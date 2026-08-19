package com.odev.task_management_system.task.repository;

import com.odev.task_management_system.task.entity.TaskAssignee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskAssigneeRepository extends JpaRepository<TaskAssignee, Long> {
    List<TaskAssignee> findAllByTask_Id(Long taskId);

    boolean existsByTask_IdAndUser_Id(Long taskId, Long userId);

    void deleteByTask_IdAndUser_Id(Long taskId, Long userId);
}
