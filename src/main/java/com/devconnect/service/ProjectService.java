package com.devconnect.service;

import com.devconnect.dto.project.CreateProjectRequest;
import com.devconnect.dto.project.ProjectApplicationRequest;
import com.devconnect.dto.project.ProjectResponse;

import java.util.List;

public interface ProjectService {

    ProjectResponse createProject(CreateProjectRequest request);

    List<ProjectResponse> getAllProjects();

    ProjectResponse getProjectById(Long id);

    List<ProjectResponse.MemberSummary> getProjectMembers(Long projectId);

    void applyToProject(Long projectId, ProjectApplicationRequest request);

    void deleteProject(Long id);
}
