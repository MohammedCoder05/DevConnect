package com.devconnect.service.impl;

import com.devconnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.dto.developer.DeveloperResponse;
import com.devconnect.exception.DuplicateResourceException;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void createDeveloperMapsRequestDtoAndRejectsDuplicateEmail() {
        Skill java = new Skill("Java", "Backend");
        java.setId(1L);

        CreateDeveloperRequest request = new CreateDeveloperRequest(
                "Riya",
                "riya@devconnect.io",
                "Backend engineer",
                3,
                "riya-dev",
                null
        );
        request.setSkillIds(List.of(1L));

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

        DeveloperResponse created = developerService.createDeveloper(request);
        assertEquals(1L, created.getId());
        assertEquals("Riya", created.getName());
        assertEquals(List.of("Java"), created.getSkills());

        when(developerRepository.findByEmailIgnoreCase("riya@devconnect.io"))
                .thenReturn(Optional.of(new Developer("Riya", "riya@devconnect.io")));
        assertThrows(DuplicateResourceException.class, () -> developerService.createDeveloper(request));
        assertEquals(2L, metrics.getTotalApiCalls());
    }
}
