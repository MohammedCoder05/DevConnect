package com.devconnect.repository;

import com.devconnect.model.Developer;
import com.devconnect.model.Project;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class JpaRepositoryTests {

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void developerRepositoryDerivedAndCustomQueriesWork() {
        Developer dev = new Developer("Riya Sharma", "riya@devconnect.io");
        dev.setBio("Backend engineer");
        dev.setSkills(List.of("Java", "Spring Boot"));

        Developer saved = developerRepository.save(dev);
        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());

        assertTrue(developerRepository.findByEmailIgnoreCase("RIYA@devconnect.io").isPresent());
        assertEquals(1, developerRepository.findByNameContainingIgnoreCase("riya").size());
        assertEquals(1, developerRepository.findBySkillName("java").size());
    }

    @Test
    void projectRepositoryQueriesWork() {
        Project project = new Project();
        project.setTitle("DevConnect");
        project.setDescription("Collaboration platform");
        project.setOwnerId(1L);
        project.setStatus("OPEN");

        Project saved = projectRepository.save(project);
        assertNotNull(saved.getId());
        assertEquals(1, projectRepository.findByStatus("OPEN").size());
        assertEquals(1, projectRepository.findByOwnerId(1L).size());
    }
}
