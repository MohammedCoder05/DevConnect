package com.devconnect.service.impl;

import com.devconnect.model.Developer;
import com.devconnect.util.DevConnectMetrics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeveloperServiceImplTest {

    private DevConnectMetrics metrics;
    private DeveloperServiceImpl developerService;

    @BeforeEach
    void setUp() {
        metrics = new DevConnectMetrics();
        developerService = new DeveloperServiceImpl(metrics);
    }

    @Test
    void createDeveloperRejectsDuplicateEmailAndMoreThanTenSkills() {
        Developer dev = new Developer(null, "Riya", "riya@devconnect.io");
        dev.setSkills(List.of("Java", "Spring"));
        Developer created = developerService.createDeveloper(dev);
        assertEquals(1L, created.getId());

        Developer duplicate = new Developer(null, "Riya 2", "RIYA@devconnect.io");
        assertThrows(RuntimeException.class, () -> developerService.createDeveloper(duplicate));

        Developer tooManySkills = new Developer(null, "Max", "max@devconnect.io");
        tooManySkills.setSkills(List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"));
        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> developerService.createDeveloper(tooManySkills));
        assertTrue(ex.getMessage().contains("Cannot have more than 10 skills"));
        assertEquals(3L, metrics.getTotalApiCalls());
    }
}
