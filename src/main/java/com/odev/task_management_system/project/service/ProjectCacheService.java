package com.odev.task_management_system.project.service;

import com.odev.task_management_system.project.dto.response.ProjectResponse;
import com.odev.task_management_system.project.entity.Project;
import com.odev.task_management_system.project.repository.ProjectRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProjectCacheService {
    private final ProjectRepository projectRepository;

    @Cacheable(cacheNames = "projects", key = "#projectId")
    @Transactional(readOnly = true)
    public ProjectResponse getCachedProject(Long projectId) {
        Project project = projectRepository.findByIdAndDeletedFalse(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Project not found: " + projectId));
        return ProjectResponse.from(project);
    }

    @CacheEvict(cacheNames = "projects", key = "#projectId")
    public void evictProject(Long projectId) {
    }
}
