package com.devconnect.dto.developer;

import com.devconnect.model.Developer;
import com.devconnect.model.Skill;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response DTO for Developer data returned by DevConnect APIs.
 */
public class DeveloperResponse {

    private Long id;
    private String name;
    private String email;
    private String bio;
    private Integer yearsOfExperience;
    private String githubUsername;
    private String linkedinUrl;
    private List<String> skills;
    private int activeProjectCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public DeveloperResponse() {}

    public static DeveloperResponse from(Developer developer) {
        DeveloperResponse response = new DeveloperResponse();
        response.id = developer.getId();
        response.name = developer.getName();
        response.email = developer.getEmail();
        response.bio = developer.getBio();
        response.yearsOfExperience = developer.getYearsOfExperience();
        response.githubUsername = developer.getGithubUsername();
        response.linkedinUrl = developer.getLinkedinUrl();

        if (developer.getSkills() != null) {
            response.skills = developer.getSkills()
                    .stream()
                    .map(Skill::getName)
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            response.skills = List.of();
        }

        if (developer.getProjectMembers() != null) {
            response.activeProjectCount = (int) developer.getProjectMembers()
                    .stream()
                    .filter(pm -> "ACTIVE".equals(pm.getStatus()))
                    .count();
        } else {
            response.activeProjectCount = 0;
        }

        response.createdAt = developer.getCreatedAt();
        response.updatedAt = developer.getUpdatedAt();
        return response;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getBio() { return bio; }
    public Integer getYearsOfExperience() { return yearsOfExperience; }
    public String getGithubUsername() { return githubUsername; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public List<String> getSkills() { return skills; }
    public int getActiveProjectCount() { return activeProjectCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
