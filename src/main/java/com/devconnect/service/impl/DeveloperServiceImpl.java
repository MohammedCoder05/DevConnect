package com.devconnect.service.impl;

import com.devconnect.model.Developer;
import com.devconnect.service.DeveloperService;
import com.devconnect.util.DevConnectMetrics;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * DeveloperServiceImpl implements all business logic for developer profiles.
 */
@Service
public class DeveloperServiceImpl implements DeveloperService {

    private static final int MAX_SKILLS = 10;

    private final Map<Long, Developer> developerStore = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);
    private final DevConnectMetrics metrics;

    public DeveloperServiceImpl(DevConnectMetrics metrics) {
        this.metrics = metrics;
    }

    @Override
    public List<Developer> getAllDevelopers() {
        metrics.incrementAndGet();
        return new ArrayList<>(developerStore.values());
    }

    @Override
    public Optional<Developer> getDeveloperById(Long id) {
        metrics.incrementAndGet();
        return Optional.ofNullable(developerStore.get(id));
    }

    @Override
    public Developer createDeveloper(Developer developer) {
        metrics.incrementAndGet();

        boolean emailTaken = developerStore.values().stream()
            .anyMatch(d -> d.getEmail() != null &&
                          d.getEmail().equalsIgnoreCase(developer.getEmail()));

        if (emailTaken) {
            throw new RuntimeException("Email already registered: " + developer.getEmail());
        }

        if (developer.getSkills() == null) {
            developer.setSkills(new ArrayList<>());
        }

        if (developer.getSkills().size() > MAX_SKILLS) {
            throw new RuntimeException("Cannot have more than 10 skills");
        }

        developer.setId(idCounter.getAndIncrement());
        developer.setCreatedAt(LocalDateTime.now());

        developerStore.put(developer.getId(), developer);
        return developer;
    }

    @Override
    public Developer updateDeveloper(Long id, Developer updatedDeveloper) {
        metrics.incrementAndGet();

        if (!developerStore.containsKey(id)) {
            throw new RuntimeException("Developer not found with id: " + id);
        }

        if (updatedDeveloper.getSkills() == null) {
            updatedDeveloper.setSkills(new ArrayList<>());
        }

        if (updatedDeveloper.getSkills().size() > MAX_SKILLS) {
            throw new RuntimeException("Cannot have more than 10 skills");
        }

        Developer existing = developerStore.get(id);
        updatedDeveloper.setId(id);
        updatedDeveloper.setCreatedAt(existing.getCreatedAt());

        developerStore.put(id, updatedDeveloper);
        return updatedDeveloper;
    }

    @Override
    public Developer patchDeveloper(Long id, Map<String, Object> updates) {
        metrics.incrementAndGet();

        Developer developer = developerStore.get(id);
        if (developer == null) {
            throw new RuntimeException("Developer not found with id: " + id);
        }

        if (updates.containsKey("name")) {
            developer.setName((String) updates.get("name"));
        }
        if (updates.containsKey("bio")) {
            developer.setBio((String) updates.get("bio"));
        }
        if (updates.containsKey("githubUrl")) {
            developer.setGithubUrl((String) updates.get("githubUrl"));
        }
        if (updates.containsKey("linkedinUrl")) {
            developer.setLinkedinUrl((String) updates.get("linkedinUrl"));
        }

        return developer;
    }

    @Override
    public void deleteDeveloper(Long id) {
        metrics.incrementAndGet();

        if (!developerStore.containsKey(id)) {
            throw new RuntimeException("Developer not found with id: " + id);
        }
        developerStore.remove(id);
    }

    @Override
    public List<Developer> searchBySkill(String skill) {
        metrics.incrementAndGet();

        if (skill == null || skill.isBlank()) {
            return new ArrayList<>(developerStore.values());
        }
        return developerStore.values().stream()
            .filter(d -> d.getSkills() != null &&
                         d.getSkills().stream()
                          .anyMatch(s -> s.equalsIgnoreCase(skill)))
            .collect(Collectors.toList());
    }

    @Override
    public List<Developer> searchByName(String name) {
        metrics.incrementAndGet();

        if (name == null || name.isBlank()) {
            return new ArrayList<>(developerStore.values());
        }
        String nameLower = name.toLowerCase();
        return developerStore.values().stream()
            .filter(d -> d.getName() != null &&
                         d.getName().toLowerCase().contains(nameLower))
            .collect(Collectors.toList());
    }
}
