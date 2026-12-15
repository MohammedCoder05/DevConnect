package com.devconnect.service.impl;

import com.devconnect.dto.project.CreateProjectRequest;
import com.devconnect.dto.project.ProjectApplicationRequest;
import com.devconnect.dto.project.ProjectResponse;
import com.devconnect.model.Developer;
import com.devconnect.model.MemberRole;
import com.devconnect.model.Project;
import com.devconnect.model.ProjectMember;
import com.devconnect.model.ProjectStatus;
import com.devconnect.model.Skill;
import com.devconnect.repository.DeveloperRepository;
import com.devconnect.repository.ProjectMemberRepository;
import com.devconnect.repository.ProjectRepository;
import com.devconnect.repository.SkillRepository;
import com.devconnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillRepository skillRepository,
            ProjectMemberRepository projectMemberRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    @Override
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        Developer owner = developerRepository.findById(request.getOwnerDeveloperId())
                .orElseThrow(() -> new RuntimeException(
                    "Developer not found with id: " + request.getOwnerDeveloperId()
                ));

        Project project = new Project();
        project.setTitle(request.getTitle());
        project.setDescription(request.getDescription());
        project.setOwner(owner);
        project.setMaxTeamSize(request.getMaxTeamSize());
        project.setDeadline(request.getDeadline());
        project.setRepositoryUrl(request.getRepositoryUrl());
        project.setStatus(ProjectStatus.OPEN);

        if (request.getRequiredSkillIds() != null && !request.getRequiredSkillIds().isEmpty()) {
            List<Skill> skills = skillRepository.findAllById(request.getRequiredSkillIds());
            project.setTechStack(new ArrayList<>(skills));
        }

        ProjectMember ownerMembership = new ProjectMember();
        ownerMembership.setProject(project);
        ownerMembership.setDeveloper(owner);
        ownerMembership.setRole(MemberRole.OWNER);
        ownerMembership.setStatus("ACTIVE");
        project.getMembers().add(ownerMembership);

        Project saved = projectRepository.save(project);
        return ProjectResponse.from(saved);
    }

    @Override
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAllWithOwnerAndTechStack()
                .stream()
                .map(ProjectResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    public ProjectResponse getProjectById(Long id) {
        Project project = projectRepository.findByIdWithOwnerAndTechStack(id)
                .orElseThrow(() -> new RuntimeException("Project not found with id: " + id));
        return ProjectResponse.from(project);
    }

    @Override
    public List<ProjectResponse.MemberSummary> getProjectMembers(Long projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new RuntimeException("Project not found with id: " + projectId);
        }
        return projectMemberRepository.findByProjectIdWithDeveloper(projectId)
                .stream()
                .map(ProjectResponse.MemberSummary::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void applyToProject(Long projectId, ProjectApplicationRequest request) {
        throw new UnsupportedOperationException("Project applications will be implemented in a later lecture");
    }

    @Override
    @Transactional
    public void deleteProject(Long id) {
        if (!projectRepository.existsById(id)) {
            throw new RuntimeException("Project not found with id: " + id);
        }
        projectRepository.deleteById(id);
    }
}
