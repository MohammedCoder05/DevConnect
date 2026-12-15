package com.devconnect.dto.skill;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating a new Skill (Ticket DC-61).
 */
public class CreateSkillRequest {

    @NotBlank(message = "Skill name is required and must not be blank")
    @Size(max = 100, message = "Skill name must not exceed 100 characters")
    private String name;

    @NotBlank(message = "Skill category is required and must not be blank")
    @Size(max = 50, message = "Skill category must not exceed 50 characters")
    private String category;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    public CreateSkillRequest() {}

    public CreateSkillRequest(String name, String category, String description) {
        this.name = name;
        this.category = category;
        this.description = description;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
