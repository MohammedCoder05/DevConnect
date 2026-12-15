package com.devconnect.service.impl;

import com.devconnect.model.Developer;
import com.devconnect.model.MemberRole;
import com.devconnect.model.Project;
import com.devconnect.model.ProjectMember;
import com.devconnect.model.ProjectStatus;
import com.devconnect.repository.DeveloperRepository;
import com.devconnect.repository.ProjectMemberRepository;
import com.devconnect.repository.ProjectRepository;
import com.devconnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            ProjectMemberRepository projectMemberRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    @Override
    public List<Project> getAllProjects() {
        return projectRepository.findAllWithOwnerAndTechStack();
    }

    @Override
    public Optional<Project> getProjectById(Long id) {
        return projectRepository.findByIdWithOwnerAndTechStack(id);
    }

    @Override
    @Transactional
    public Project createProject(Project project) {
        if (project.getTitle() == null || project.getTitle().isBlank()) {
            throw new RuntimeException("Project title is required");
        }
        if (project.getOwner() == null || project.getOwner().getId() == null) {
            throw new RuntimeException("Project owner ID is required");
        }

        Developer owner = developerRepository.findById(project.getOwner().getId())
            .orElseThrow(() -> new RuntimeException("Developer not found: " + project.getOwner().getId()));

        project.setOwner(owner);
        if (project.getStatus() == null) {
            project.setStatus(ProjectStatus.OPEN);
        }

        ProjectMember ownerMember = new ProjectMember();
        ownerMember.setProject(project);
        ownerMember.setDeveloper(owner);
        ownerMember.setRole(MemberRole.OWNER);
        project.getMembers().add(ownerMember);

        return projectRepository.save(project);
    }

    @Override
    public List<ProjectMember> getProjectMembers(Long projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new RuntimeException("Project not found: " + projectId);
        }
        return projectMemberRepository.findByProjectIdWithDeveloper(projectId);
    }

    @Override
    @Transactional
    public void deleteProject(Long id) {
        if (!projectRepository.existsById(id)) {
            throw new RuntimeException("Project not found: " + id);
        }
        projectRepository.deleteById(id);
    }
}
