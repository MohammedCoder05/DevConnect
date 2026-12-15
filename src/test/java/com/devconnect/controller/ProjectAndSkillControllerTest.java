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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ProjectAndSkillControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void projectDtoValidationAndEndpointsWork() throws Exception {
        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Java\",\"category\":\"Backend\",\"description\":\"Core language\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(post("/api/v1/developers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Riya",
                          "email": "riya@devconnect.io",
                          "yearsOfExperience": 3
                        }
                        """))
                .andExpect(status().isCreated());

        String futureDate = LocalDate.now().plusMonths(3).toString();
        String validProjectBody = """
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
                .content(validProjectBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.ownerSummary.id").value(1))
                .andExpect(jsonPath("$.ownerSummary.name").value("Riya"))
                .andExpect(jsonPath("$.requiredSkills[0]").value("Java"))
                .andExpect(jsonPath("$.currentMemberCount").value(1));

        mockMvc.perform(get("/api/v1/projects/1/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].role").value("OWNER"))
                .andExpect(jsonPath("$[0].developerSummary.name").value("Riya"));

        mockMvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void invalidProjectAndApplicationRequestsFailValidation() throws Exception {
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

        mockMvc.perform(post("/api/v1/projects/1/apply")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"applicantDeveloperId\": 0, \"applicationMessage\": \"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void skillValidationAndEndpointsWork() throws Exception {
        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"category\":\"\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Java\",\"category\":\"Backend\",\"description\":\"JVM language\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Java"))
                .andExpect(jsonPath("$.category").value("Backend"));

        mockMvc.perform(get("/api/v1/skills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }
}
