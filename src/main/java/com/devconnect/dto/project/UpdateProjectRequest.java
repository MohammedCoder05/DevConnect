package com.devconnect.dto.project;

import com.devconnect.model.ProjectStatus;
import com.devconnect.validation.NoHtmlContent;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * Request DTO for FULL update (PUT /api/v1/projects/{id}).
 *
 * Required fields (title, description, status, requiredSkillIds) replace existing values.
 * Optional fields (maxTeamSize, deadline, repositoryUrl) also replace existing values
 * (omitted or null clears them). Server-managed fields (id, owner, members, createdAt)
 * are preserved.
 */
public class UpdateProjectRequest {

    @NotBlank(message = "Project title is required and must not be blank")
    @Size(min = 3, max = 200, message = "Project title must be between 3 and 200 characters")
    private String title;

    @NotBlank(message = "Project description is required and must not be blank")
    @Size(min = 20, max = 5000, message = "Description must be between 20 and 5000 characters")
    @NoHtmlContent(message = "Description must not contain HTML tags")
    private String description;

    @NotNull(message = "Project status is required")
    private ProjectStatus status;

    @Positive(message = "Max team size must be a positive number")
    private Integer maxTeamSize;

    @Future(message = "Project deadline must be a future date")
    private LocalDate deadline;

    @Size(max = 500, message = "Repository URL must not exceed 500 characters")
    private String repositoryUrl;

    @NotNull(message = "Required skill IDs list must be provided")
    private List<@NotNull @Positive Long> requiredSkillIds;

    public UpdateProjectRequest() {}

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus status) { this.status = status; }

    public Integer getMaxTeamSize() { return maxTeamSize; }
    public void setMaxTeamSize(Integer maxTeamSize) { this.maxTeamSize = maxTeamSize; }

    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }

    public String getRepositoryUrl() { return repositoryUrl; }
    public void setRepositoryUrl(String repositoryUrl) { this.repositoryUrl = repositoryUrl; }

    public List<Long> getRequiredSkillIds() { return requiredSkillIds; }
    public void setRequiredSkillIds(List<Long> requiredSkillIds) { this.requiredSkillIds = requiredSkillIds; }
}
