package com.devconnect.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Developer represents a user's profile on DevConnect.
 * This is a plain Java class (POJO) for now.
 * In Lecture 4, we will add JPA annotations to persist it in a database.
 */
public class Developer {

    private Long id;
    private String name;
    private String email;
    private String bio;
    private List<String> skills;        // e.g., ["Java", "Spring Boot", "React"]
    private String githubUrl;
    private String linkedinUrl;
    private LocalDateTime createdAt;

    // ─── Constructors ────────────────────────────────────────────

    public Developer() {}

    public Developer(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.skills = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
    }

    // ─── Getters and Setters ─────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }

    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }

    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
