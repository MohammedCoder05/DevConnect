package com.devconnect.service.impl;

import com.devconnect.model.Developer;
import com.devconnect.repository.DeveloperRepository;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeveloperServiceImplTest {

    @Mock
    private DeveloperRepository developerRepository;

    private DevConnectMetrics metrics;
    private DeveloperServiceImpl developerService;

    @BeforeEach
    void setUp() {
        metrics = new DevConnectMetrics();
        developerService = new DeveloperServiceImpl(developerRepository, metrics);
    }

    @Test
    void createDeveloperRejectsDuplicateEmailAndMoreThanTenSkills() {
        Developer dev = new Developer("Riya", "riya@devconnect.io");
        dev.setSkills(List.of("Java", "Spring"));

        when(developerRepository.findByEmailIgnoreCase("riya@devconnect.io"))
                .thenReturn(Optional.empty());
        when(developerRepository.save(any(Developer.class)))
                .thenAnswer(invocation -> {
                    Developer saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        Developer created = developerService.createDeveloper(dev);
        assertEquals(1L, created.getId());

        when(developerRepository.findByEmailIgnoreCase("RIYA@devconnect.io"))
                .thenReturn(Optional.of(created));
        Developer duplicate = new Developer("Riya 2", "RIYA@devconnect.io");
        assertThrows(RuntimeException.class, () -> developerService.createDeveloper(duplicate));

        when(developerRepository.findByEmailIgnoreCase("max@devconnect.io"))
                .thenReturn(Optional.empty());
        Developer tooManySkills = new Developer("Max", "max@devconnect.io");
        tooManySkills.setSkills(List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"));
        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> developerService.createDeveloper(tooManySkills));
        assertTrue(ex.getMessage().contains("Cannot have more than 10 skills"));
        assertEquals(3L, metrics.getTotalApiCalls());
    }
}
