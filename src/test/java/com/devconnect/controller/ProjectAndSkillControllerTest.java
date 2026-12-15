package com.devconnect.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ProjectAndSkillControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void projectFullLifecyclePutPatchSearchAndDeveloperLookupWork() throws Exception {
        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Java\",\"category\":\"Backend\",\"description\":\"Core language\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"PostgreSQL\",\"category\":\"Database\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/developers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Riya\",\"email\":\"riya@devconnect.io\",\"yearsOfExperience\":3}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/developers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Arjun\",\"email\":\"arjun@devconnect.io\",\"yearsOfExperience\":4}"))
                .andExpect(status().isCreated());

        String futureDate = LocalDate.now().plusMonths(3).toString();
        String createProjectBody = """
                {
                  "title": "DevConnect API",
                  "description": "A collaborative developer platform built with Spring Boot and PostgreSQL.",
                  "ownerDeveloperId": 1,
                  "maxTeamSize": 5,
                  "deadline": "%s",
                  "repositoryUrl": "https://github.com/devconnect/api",
                  "requiredSkillIds": [1]
                }
                """.formatted(futureDate);

        mockMvc.perform(post("/api/v1/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createProjectBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.ownerSummary.id").value(1))
                .andExpect(jsonPath("$.ownerSummary.name").value("Riya"))
                .andExpect(jsonPath("$.requiredSkills[0]").value("Java"))
                .andExpect(jsonPath("$.currentMemberCount").value(1));

        // Unknown ID -> 404
        mockMvc.perform(get("/api/v1/projects/999"))
                .andExpect(status().isNotFound());

        // Partial update (PATCH): only status and title change; untouched fields and explicit null stay unchanged
        mockMvc.perform(patch("/api/v1/projects/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"DevConnect Platform\",\"status\":\"IN_PROGRESS\",\"repositoryUrl\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("DevConnect Platform"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.repositoryUrl").value("https://github.com/devconnect/api"))
                .andExpect(jsonPath("$.maxTeamSize").value(5));

        // Full update (PUT): replaces editable fields, clears omitted optional fields
        mockMvc.perform(put("/api/v1/projects/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "title": "DevConnect v2",
                          "description": "Updated collaboration platform using Java and PostgreSQL.",
                          "status": "OPEN",
                          "requiredSkillIds": [1, 2]
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("DevConnect v2"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.maxTeamSize").doesNotExist())
                .andExpect(jsonPath("$.repositoryUrl").doesNotExist())
                .andExpect(jsonPath("$.requiredSkills", hasSize(2)));

        // Skill-based search (matching & non-matching)
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "postgresql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("DevConnect v2"));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Apply to project (end-to-end JPA) + duplicate conflict
        mockMvc.perform(post("/api/v1/projects/1/apply")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"applicantDeveloperId\": 2, \"applicationMessage\": \"Excited to contribute!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.developerSummary.name").value("Arjun"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(post("/api/v1/projects/1/apply")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"applicantDeveloperId\": 2, \"applicationMessage\": \"Applying again\"}"))
                .andExpect(status().isConflict());

        // Projects by developer ID (both owner and applicant member) without duplicates
        mockMvc.perform(get("/api/v1/projects/developer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/developer/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/1/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void invalidProjectAndSkillRequestsFailWithExpectedStatusCodes() throws Exception {
        String invalidProject = """
                {
                  "title": "Ab",
                  "description": "<b>Too short with HTML</b>",
                  "ownerDeveloperId": -1,
                  "requiredSkillIds": [-5]
                }
                """;

        mockMvc.perform(post("/api/v1/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidProject))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Java\",\"category\":\"Backend\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"java\",\"category\":\"Backend\"}"))
                .andExpect(status().isConflict());
    }
}
