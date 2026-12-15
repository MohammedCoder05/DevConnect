package com.devconnect.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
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
class DeveloperControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private void createSkill(String name, String category) throws Exception {
        mockMvc.perform(post("/api/v1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"%s\",\"category\":\"%s\"}".formatted(name, category)))
                .andExpect(status().isCreated());
    }

    private void createDeveloper(String name, String email, int years, String skillIdsJson) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "bio": "Backend engineer",
                  "yearsOfExperience": %d,
                  "githubUsername": "riya-dev",
                  "linkedinUrl": "https://linkedin.com/in/riya",
                  "skillIds": %s
                }
                """.formatted(name, email, years, skillIdsJson);

        mockMvc.perform(post("/api/v1/developers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void createRetrieveFullUpdatePartialUpdateAndDeleteDeveloper() throws Exception {
        createSkill("Java", "Backend");
        createSkill("Spring Boot", "Backend");
        createDeveloper("Riya Sharma", "riya@devconnect.io", 4, "[1]");

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Riya Sharma"))
                .andExpect(jsonPath("$.bio").value("Backend engineer"))
                .andExpect(jsonPath("$.githubUsername").value("riya-dev"));

        // Unknown ID -> 404
        mockMvc.perform(get("/api/v1/developers/999"))
                .andExpect(status().isNotFound());

        // Partial update (PATCH): only bio changes; untouched fields and explicit null stay unchanged
        mockMvc.perform(patch("/api/v1/developers/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bio\":\"Senior backend engineer\",\"githubUsername\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Riya Sharma"))
                .andExpect(jsonPath("$.bio").value("Senior backend engineer"))
                .andExpect(jsonPath("$.githubUsername").value("riya-dev"))
                .andExpect(jsonPath("$.yearsOfExperience").value(4));

        // Full update (PUT): replaces full profile; omitted optional fields are cleared
        mockMvc.perform(put("/api/v1/developers/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Riya S.",
                          "email": "riya.updated@devconnect.io",
                          "yearsOfExperience": 5,
                          "skillIds": [2]
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Riya S."))
                .andExpect(jsonPath("$.email").value("riya.updated@devconnect.io"))
                .andExpect(jsonPath("$.yearsOfExperience").value(5))
                .andExpect(jsonPath("$.bio").doesNotExist())
                .andExpect(jsonPath("$.githubUsername").doesNotExist())
                .andExpect(jsonPath("$.skills", hasSize(1)))
                .andExpect(jsonPath("$.skills[0]").value("Spring Boot"));

        mockMvc.perform(delete("/api/v1/developers/1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailReturnsConflictAndInvalidInputReturnsBadRequest() throws Exception {
        createDeveloper("Riya", "riya@devconnect.io", 3, "[]");

        mockMvc.perform(post("/api/v1/developers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Riya Copy",
                          "email": "RIYA@devconnect.io",
                          "yearsOfExperience": 2
                        }
                        """))
                .andExpect(status().isConflict());

        String invalidBody = """
                {
                  "name": "",
                  "email": "not-an-email",
                  "bio": "<script>alert(1)</script>",
                  "yearsOfExperience": -2,
                  "githubUsername": "-invalid-"
                }
                """;

        mockMvc.perform(post("/api/v1/developers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchProjectsByDeveloperSortAndMetricsWork() throws Exception {
        createSkill("Python", "Backend");
        createSkill("Java", "Backend");
        createDeveloper("Zara", "zara@devconnect.io", 3, "[1]");
        createDeveloper("Arjun", "arjun@devconnect.io", 5, "[2]");

        // Skill-based search (matching & non-matching)
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Arjun"));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Create a project owned by Arjun (id=2)
        mockMvc.perform(post("/api/v1/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "title": "DevConnect Core",
                          "description": "Backend API built with Spring Boot and PostgreSQL.",
                          "ownerDeveloperId": 2,
                          "deadline": "%s",
                          "requiredSkillIds": [2]
                        }
                        """.formatted(LocalDate.now().plusMonths(2))))
                .andExpect(status().isCreated());

        // Projects by developer ID via /api/v1/developers/{id}/projects
        mockMvc.perform(get("/api/v1/developers/2/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("DevConnect Core"));

        mockMvc.perform(get("/api/v1/developers/999/projects"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/developers").param("sort", "name").param("order", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Arjun"))
                .andExpect(jsonPath("$[1].name").value("Zara"));

        mockMvc.perform(get("/api/v1/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApiCalls", greaterThanOrEqualTo(4)));
    }
}
