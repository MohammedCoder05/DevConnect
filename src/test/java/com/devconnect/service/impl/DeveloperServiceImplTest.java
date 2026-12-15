package com.devconnect.service.impl;

import com.devconnect.model.Developer;
import com.devconnect.model.Skill;
import com.devconnect.repository.DeveloperRepository;
import com.devconnect.repository.SkillRepository;
import com.devconnect.util.DevConnectMetrics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeveloperServiceImplTest {

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    private DevConnectMetrics metrics;
    private DeveloperServiceImpl developerService;

    @BeforeEach
    void setUp() {
        metrics = new DevConnectMetrics();
        developerService = new DeveloperServiceImpl(developerRepository, skillRepository, metrics);
    }

    @Test
    void createDeveloperLinksSkillIdsAndEnforcesRules() {
        Skill java = new Skill("Java", "Backend");
        java.setId(1L);
        Developer dev = new Developer("Riya", "riya@devconnect.io");

        when(developerRepository.findByEmailIgnoreCase("riya@devconnect.io"))
                .thenReturn(Optional.empty());
        when(skillRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(java));
        when(developerRepository.save(any(Developer.class)))
                .thenAnswer(invocation -> {
                    Developer saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        Developer created = developerService.createDeveloper(dev, List.of(1L));
        assertEquals(1L, created.getId());
        assertEquals(1, created.getSkills().size());
        assertEquals("Java", created.getSkills().get(0).getName());

        when(developerRepository.findByEmailIgnoreCase("max@devconnect.io"))
                .thenReturn(Optional.empty());
        List<Skill> elevenSkills = IntStream.rangeClosed(1, 11)
                .mapToObj(i -> new Skill("Skill" + i, "General"))
                .toList();
        Developer tooManySkills = new Developer("Max", "max@devconnect.io");
        tooManySkills.setSkills(elevenSkills);

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> developerService.createDeveloper(tooManySkills));
        assertTrue(ex.getMessage().contains("Cannot have more than 10 skills"));
        assertEquals(2L, metrics.getTotalApiCalls());
    }
}
