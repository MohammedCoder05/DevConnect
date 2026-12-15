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

    private void createDeveloper(String name, String email, String skillIdsParam) throws Exception {
        String url = skillIdsParam == null
                ? "/api/v1/developers"
                : "/api/v1/developers?skillIds=" + skillIdsParam;
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "bio": "Backend engineer"
                }
                """.formatted(name, email);

        mockMvc.perform(post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void createGetUpdatePatchAndDeleteDeveloper() throws Exception {
        createSkill("Java", "Backend");
        createSkill("Spring Boot", "Backend");
        createDeveloper("Riya Sharma", "riya@devconnect.io", "1");

        mockMvc.perform(post("/api/v1/developers/1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[2]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills", hasSize(2)));

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Riya Sharma"))
                .andExpect(jsonPath("$.skills", hasSize(2)));

        mockMvc.perform(get("/api/v1/developers/999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/developers/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bio\":\"Updated bio\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Updated bio"));

        mockMvc.perform(put("/api/v1/developers/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Riya S\",\"email\":\"riya@devconnect.io\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Riya S"));

        mockMvc.perform(delete("/api/v1/developers/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void searchSortAndMetricsWorkAcrossLayers() throws Exception {
        createSkill("Python", "Backend");
        createSkill("Java", "Backend");
        createDeveloper("Zara", "zara@devconnect.io", "1");
        createDeveloper("Arjun", "arjun@devconnect.io", "2");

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
