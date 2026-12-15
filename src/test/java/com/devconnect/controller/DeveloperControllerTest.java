package com.devconnect.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
                  "skillIds": %s
                }
                """.formatted(name, email, years, skillIdsJson);

        mockMvc.perform(post("/api/v1/developers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void createGetUpdateAndDeleteDeveloperWithDtos() throws Exception {
        createSkill("Java", "Backend");
        createSkill("Spring Boot", "Backend");
        createDeveloper("Riya Sharma", "riya@devconnect.io", 4, "[1]");

        mockMvc.perform(post("/api/v1/developers/1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[2]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills", hasSize(2)))
                .andExpect(jsonPath("$.skills[0]").value("Java"))
                .andExpect(jsonPath("$.skills[1]").value("Spring Boot"));

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Riya Sharma"))
                .andExpect(jsonPath("$.yearsOfExperience").value(4))
                .andExpect(jsonPath("$.githubUsername").value("riya-dev"));

        mockMvc.perform(put("/api/v1/developers/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bio\":\"Updated bio without HTML\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Riya Sharma"))
                .andExpect(jsonPath("$.bio").value("Updated bio without HTML"));

        mockMvc.perform(delete("/api/v1/developers/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void invalidDeveloperPayloadIsRejectedWith400() throws Exception {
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
    void searchSortAndMetricsWorkWithDtos() throws Exception {
        createSkill("Python", "Backend");
        createSkill("Java", "Backend");
        createDeveloper("Zara", "zara@devconnect.io", 3, "[1]");
        createDeveloper("Arjun", "arjun@devconnect.io", 5, "[2]");

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Arjun"));

        mockMvc.perform(get("/api/v1/developers").param("sort", "name").param("order", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Arjun"))
                .andExpect(jsonPath("$[1].name").value("Zara"));

        mockMvc.perform(get("/api/v1/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApiCalls", greaterThanOrEqualTo(4)));
    }
}
