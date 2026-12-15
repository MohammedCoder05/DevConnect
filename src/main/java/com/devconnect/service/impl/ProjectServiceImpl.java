package com.devconnect.service.impl;

import com.devconnect.model.Project;
import com.devconnect.service.ProjectService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final Map<Long, Project> projectStore = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    @Override
    public List<Project> getAllProjects() {
        return new ArrayList<>(projectStore.values());
    }

    @Override
    public Optional<Project> getProjectById(Long id) {
        return Optional.ofNullable(projectStore.get(id));
    }

    @Override
    public Project createProject(Project project) {
        if (project.getTitle() == null || project.getTitle().isBlank()) {
            throw new RuntimeException("Project title is required");
        }
        project.setId(idCounter.getAndIncrement());
        project.setStatus("OPEN");
        project.setCreatedAt(LocalDateTime.now());
        projectStore.put(project.getId(), project);
        return project;
    }

    @Override
    public void deleteProject(Long id) {
        if (!projectStore.containsKey(id)) {
            throw new RuntimeException("Project not found: " + id);
        }
        projectStore.remove(id);
    }
}
