package com.devconnect.dto.skill;

import com.devconnect.model.Skill;

/**
 * Response DTO for Skill data (Ticket DC-61).
 */
public class SkillResponse {

    private Long id;
    private String name;
    private String category;
    private String description;

    public SkillResponse() {}

    public static SkillResponse from(Skill skill) {
        SkillResponse response = new SkillResponse();
        response.id = skill.getId();
        response.name = skill.getName();
        response.category = skill.getCategory();
        response.description = skill.getDescription();
        return response;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
}
