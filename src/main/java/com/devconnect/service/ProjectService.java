package com.devconnect.service;

import com.devconnect.model.Project;
import com.devconnect.model.ProjectMember;

import java.util.List;
import java.util.Optional;

public interface ProjectService {
    List<Project> getAllProjects();
    Optional<Project> getProjectById(Long id);
    Project createProject(Project project);
    List<ProjectMember> getProjectMembers(Long projectId);
    void deleteProject(Long id);
}
