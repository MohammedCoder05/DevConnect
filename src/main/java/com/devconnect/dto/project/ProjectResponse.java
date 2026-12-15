package com.devconnect.dto.project;

import com.devconnect.dto.developer.DeveloperSummaryResponse;
import com.devconnect.model.Project;
import com.devconnect.model.ProjectMember;
import com.devconnect.model.Skill;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response DTO for Project data returned by DevConnect APIs (Ticket DC-65).
 */
public class ProjectResponse {

    private Long id;
    private String title;
    private String description;
    private DeveloperSummaryResponse ownerSummary;
    private Integer maxTeamSize;
    private int currentMemberCount;
    private LocalDate deadline;
    private String repositoryUrl;
    private String status;
    private List<String> requiredSkills;
    private List<MemberSummary> members;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static class MemberSummary {
        private DeveloperSummaryResponse developerSummary;
        private String role;
        private String status;

        public MemberSummary() {}

        public static MemberSummary from(ProjectMember pm) {
            MemberSummary summary = new MemberSummary();
            summary.developerSummary = DeveloperSummaryResponse.from(pm.getDeveloper());
            summary.role = pm.getRole() != null ? pm.getRole().name() : null;
            summary.status = pm.getStatus();
            return summary;
        }

        public DeveloperSummaryResponse getDeveloperSummary() { return developerSummary; }
        public String getRole() { return role; }
        public String getStatus() { return status; }
    }

    public ProjectResponse() {}

    public static ProjectResponse from(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.id = project.getId();
        response.title = project.getTitle();
        response.description = project.getDescription();
        response.ownerSummary = project.getOwner() != null
                ? DeveloperSummaryResponse.from(project.getOwner())
                : null;
        response.maxTeamSize = project.getMaxTeamSize();
        response.deadline = project.getDeadline();
        response.repositoryUrl = project.getRepositoryUrl();
        response.status = project.getStatus() != null ? project.getStatus().name() : null;

        if (project.getTechStack() != null) {
            response.requiredSkills = project.getTechStack()
                    .stream()
                    .map(Skill::getName)
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            response.requiredSkills = List.of();
        }

        if (project.getMembers() != null) {
            response.members = project.getMembers()
                    .stream()
                    .map(MemberSummary::from)
                    .collect(Collectors.toList());

            response.currentMemberCount = (int) project.getMembers()
                    .stream()
                    .filter(pm -> "ACTIVE".equals(pm.getStatus()))
                    .count();
        } else {
            response.members = List.of();
            response.currentMemberCount = 0;
        }

        response.createdAt = project.getCreatedAt();
        response.updatedAt = project.getUpdatedAt();
        return response;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public DeveloperSummaryResponse getOwnerSummary() { return ownerSummary; }
    public Integer getMaxTeamSize() { return maxTeamSize; }
    public int getCurrentMemberCount() { return currentMemberCount; }
    public LocalDate getDeadline() { return deadline; }
    public String getRepositoryUrl() { return repositoryUrl; }
    public String getStatus() { return status; }
    public List<String> getRequiredSkills() { return requiredSkills; }
    public List<MemberSummary> getMembers() { return members; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
