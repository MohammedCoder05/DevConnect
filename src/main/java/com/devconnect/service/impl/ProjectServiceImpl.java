package com.devconnect.service.impl;

import com.devconnect.dto.project.CreateProjectRequest;
import com.devconnect.dto.project.PatchProjectRequest;
import com.devconnect.dto.project.ProjectApplicationRequest;
import com.devconnect.dto.project.ProjectResponse;
import com.devconnect.dto.project.UpdateProjectRequest;
import com.devconnect.exception.BadRequestException;
import com.devconnect.exception.DuplicateResourceException;
import com.devconnect.exception.ResourceNotFoundException;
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
                .orElseThrow(() -> new ResourceNotFoundException(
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
        project.setTechStack(resolveSkills(request.getRequiredSkillIds()));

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
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        return ProjectResponse.from(project);
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long id, UpdateProjectRequest request) {
        Project project = projectRepository.findByIdWithOwnerAndTechStack(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));

        // Full update (PUT): replace all editable fields while preserving id, owner, members, createdAt
        project.setTitle(request.getTitle());
        project.setDescription(request.getDescription());
        project.setStatus(request.getStatus());
        project.setMaxTeamSize(request.getMaxTeamSize());
        project.setDeadline(request.getDeadline());
        project.setRepositoryUrl(request.getRepositoryUrl());
        project.setTechStack(resolveSkills(request.getRequiredSkillIds()));

        Project saved = projectRepository.save(project);
        return ProjectResponse.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponse patchProject(Long id, PatchProjectRequest request) {
        Project project = projectRepository.findByIdWithOwnerAndTechStack(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));

        if (request.getTitle() != null) {
            if (request.getTitle().isBlank()) {
                throw new BadRequestException("Project title must not be blank");
            }
            project.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            if (request.getDescription().isBlank()) {
                throw new BadRequestException("Project description must not be blank");
            }
            project.setDescription(request.getDescription());
        }
        if (request.getStatus() != null) {
            project.setStatus(request.getStatus());
        }
        if (request.getMaxTeamSize() != null) {
            project.setMaxTeamSize(request.getMaxTeamSize());
        }
        if (request.getDeadline() != null) {
            project.setDeadline(request.getDeadline());
        }
        if (request.getRepositoryUrl() != null) {
            project.setRepositoryUrl(request.getRepositoryUrl());
        }
        if (request.getRequiredSkillIds() != null) {
            project.setTechStack(resolveSkills(request.getRequiredSkillIds()));
        }

        Project saved = projectRepository.save(project);
        return ProjectResponse.from(saved);
    }

    @Override
    public List<ProjectResponse> searchBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return getAllProjects();
        }
        return projectRepository.findBySkillName(skill.trim())
                .stream()
                .map(ProjectResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    public List<ProjectResponse> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
        return projectRepository.findByDeveloperId(developerId)
                .stream()
                .map(ProjectResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    public List<ProjectResponse.MemberSummary> getProjectMembers(Long projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ResourceNotFoundException("Project not found with id: " + projectId);
        }
        return projectMemberRepository.findByProjectIdWithDeveloper(projectId)
                .stream()
                .map(ProjectResponse.MemberSummary::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProjectResponse.MemberSummary applyToProject(Long projectId, ProjectApplicationRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        Developer applicant = developerRepository.findById(request.getApplicantDeveloperId())
                .orElseThrow(() -> new ResourceNotFoundException(
                    "Developer not found with id: " + request.getApplicantDeveloperId()
                ));

        if (project.getStatus() != ProjectStatus.OPEN) {
            throw new BadRequestException("Project is not open for applications");
        }

        if (projectMemberRepository.existsByProjectAndDeveloper(project, applicant)) {
            throw new DuplicateResourceException("Developer is already associated with this project");
        }

        if (project.getMaxTeamSize() != null
                && projectMemberRepository.countByProjectAndStatus(project, "ACTIVE") >= project.getMaxTeamSize()) {
            throw new DuplicateResourceException("Project team is already at full capacity");
        }

        ProjectMember application = new ProjectMember();
        application.setProject(project);
        application.setDeveloper(applicant);
        application.setRole(MemberRole.CONTRIBUTOR);
        application.setStatus("PENDING");

        ProjectMember saved = projectMemberRepository.save(application);
        return ProjectResponse.MemberSummary.from(saved);
    }

    @Override
    @Transactional
    public void deleteProject(Long id) {
        if (!projectRepository.existsById(id)) {
            throw new ResourceNotFoundException("Project not found with id: " + id);
        }
        projectRepository.deleteById(id);
    }

    private List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> distinctIds = skillIds.stream().distinct().toList();
        List<Skill> skills = skillRepository.findAllById(distinctIds);
        if (skills.size() != distinctIds.size()) {
            throw new ResourceNotFoundException("One or more skill IDs were not found");
        }
        return new ArrayList<>(skills);
    }
}
