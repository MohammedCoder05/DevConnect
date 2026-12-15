package com.devconnect.service.impl;

import com.devconnect.model.Developer;
import com.devconnect.repository.DeveloperRepository;
import com.devconnect.service.DeveloperService;
import com.devconnect.util.DevConnectMetrics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DeveloperServiceImpl uses DeveloperRepository for all data operations.
 */
@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {

    private static final int MAX_SKILLS = 10;

    private final DeveloperRepository developerRepository;
    private final DevConnectMetrics metrics;

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            DevConnectMetrics metrics) {
        this.developerRepository = developerRepository;
        this.metrics = metrics;
    }

    @Override
    public List<Developer> getAllDevelopers() {
        metrics.incrementAndGet();
        return developerRepository.findAll();
    }

    @Override
    public Optional<Developer> getDeveloperById(Long id) {
        metrics.incrementAndGet();
        return developerRepository.findById(id);
    }

    @Override
    @Transactional
    public Developer createDeveloper(Developer developer) {
        metrics.incrementAndGet();

        if (developerRepository.findByEmailIgnoreCase(developer.getEmail()).isPresent()) {
            throw new RuntimeException("Email already registered: " + developer.getEmail());
        }

        if (developer.getSkills() == null) {
            developer.setSkills(new ArrayList<>());
        }

        if (developer.getSkills().size() > MAX_SKILLS) {
            throw new RuntimeException("Cannot have more than 10 skills");
        }

        return developerRepository.save(developer);
    }

    @Override
    @Transactional
    public Developer updateDeveloper(Long id, Developer updatedDeveloper) {
        metrics.incrementAndGet();

        if (!developerRepository.existsById(id)) {
            throw new RuntimeException("Developer not found: " + id);
        }

        if (updatedDeveloper.getSkills() == null) {
            updatedDeveloper.setSkills(new ArrayList<>());
        }

        if (updatedDeveloper.getSkills().size() > MAX_SKILLS) {
            throw new RuntimeException("Cannot have more than 10 skills");
        }

        updatedDeveloper.setId(id);
        return developerRepository.save(updatedDeveloper);
    }

    @Override
    @Transactional
    public Developer patchDeveloper(Long id, Map<String, Object> updates) {
        metrics.incrementAndGet();

        Developer developer = developerRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Developer not found: " + id));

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

        return developerRepository.save(developer);
    }

    @Override
    @Transactional
    public void deleteDeveloper(Long id) {
        metrics.incrementAndGet();

        if (!developerRepository.existsById(id)) {
            throw new RuntimeException("Developer not found: " + id);
        }
        developerRepository.deleteById(id);
    }

    @Override
    public List<Developer> searchBySkill(String skill) {
        metrics.incrementAndGet();

        if (skill == null || skill.isBlank()) {
            return developerRepository.findAll();
        }
        return developerRepository.findBySkillName(skill);
    }

    @Override
    public List<Developer> searchByName(String name) {
        metrics.incrementAndGet();

        if (name == null || name.isBlank()) {
            return developerRepository.findAll();
        }
        return developerRepository.findByNameContainingIgnoreCase(name);
    }
}
