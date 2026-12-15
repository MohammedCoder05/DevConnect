package com.devconnect.service;

import com.devconnect.dto.project.CreateProjectRequest;
import com.devconnect.dto.project.PatchProjectRequest;
import com.devconnect.dto.project.ProjectApplicationRequest;
import com.devconnect.dto.project.ProjectResponse;
import com.devconnect.dto.project.UpdateProjectRequest;

import java.util.List;

public interface ProjectService {

    ProjectResponse createProject(CreateProjectRequest request);

    List<ProjectResponse> getAllProjects();

    ProjectResponse getProjectById(Long id);

    ProjectResponse updateProject(Long id, UpdateProjectRequest request);

    ProjectResponse patchProject(Long id, PatchProjectRequest request);

    List<ProjectResponse> searchBySkill(String skill);

    List<ProjectResponse> getProjectsByDeveloperId(Long developerId);

    List<ProjectResponse.MemberSummary> getProjectMembers(Long projectId);

    ProjectResponse.MemberSummary applyToProject(Long projectId, ProjectApplicationRequest request);

    void deleteProject(Long id);
}
