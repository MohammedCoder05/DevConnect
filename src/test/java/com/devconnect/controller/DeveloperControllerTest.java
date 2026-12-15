package com.devconnect.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DeveloperController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class DeveloperControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private void createDeveloper(String name, String email, String skillsJson) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "bio": "Backend engineer",
                  "skills": %s
                }
                """.formatted(name, email, skillsJson);

        mockMvc.perform(post("/api/v1/developers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void createAndGetDeveloperById() throws Exception {
        String body = """
                {
                  "name": "Riya Sharma",
                  "email": "riya@devconnect.io",
                  "bio": "Full-stack developer",
                  "skills": ["Java", "Spring Boot"]
                }
                """;

        mockMvc.perform(post("/api/v1/developers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Riya Sharma"))
                .andExpect(jsonPath("$.skills", hasSize(2)));

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("riya@devconnect.io"));

        mockMvc.perform(get("/api/v1/developers/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createDeveloperRejectsDuplicateEmailWithConflict() throws Exception {
        createDeveloper("Riya", "riya@devconnect.io", "[\"Java\"]");

        String duplicateBody = """
                {
                  "name": "Riya Copy",
                  "email": "RIYA@devconnect.io"
                }
                """;

        mockMvc.perform(post("/api/v1/developers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(duplicateBody))
                .andExpect(status().isConflict());
    }

    @Test
    void updatePatchAndDeleteDeveloper() throws Exception {
        createDeveloper("Riya", "riya@devconnect.io", "[\"Java\"]");

        mockMvc.perform(patch("/api/v1/developers/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bio\":\"Updated bio\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Riya"))
                .andExpect(jsonPath("$.bio").value("Updated bio"));

        mockMvc.perform(put("/api/v1/developers/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Riya S\",\"email\":\"riya@devconnect.io\",\"skills\":[\"Go\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Riya S"))
                .andExpect(jsonPath("$.skills[0]").value("Go"));

        mockMvc.perform(delete("/api/v1/developers/1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchAndSortDevelopers() throws Exception {
        createDeveloper("Zara", "zara@devconnect.io", "[\"Python\"]");
        createDeveloper("Arjun", "arjun@devconnect.io", "[\"Java\", \"React\"]");

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Arjun"));

        mockMvc.perform(get("/api/v1/developers")
                .param("sort", "name")
                .param("order", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Arjun"))
                .andExpect(jsonPath("$[1].name").value("Zara"));

        mockMvc.perform(get("/api/v1/developers")
                .param("sort", "name")
                .param("order", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Zara"))
                .andExpect(jsonPath("$[1].name").value("Arjun"));
    }

    @Test
    void replaceAndAddDeveloperSkillsTickets() throws Exception {
        createDeveloper("Riya", "riya@devconnect.io", "[\"Java\"]");

        mockMvc.perform(patch("/api/v1/developers/1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"skills\":[\"Java\",\"Python\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills", hasSize(2)));

        mockMvc.perform(post("/api/v1/developers/1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"skill\":\"Kubernetes\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills", hasSize(3)));

        mockMvc.perform(post("/api/v1/developers/1/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"skill\":\"kubernetes\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/developers/1/skills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }
}
