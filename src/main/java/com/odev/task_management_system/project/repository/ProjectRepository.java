package com.odev.task_management_system.project.repository;

import com.odev.task_management_system.project.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    Optional<Project> findByIdAndDeletedFalse(Long id);
    List<Project> findAllByOwner_IdAndDeletedFalse(Long ownerId);
}
