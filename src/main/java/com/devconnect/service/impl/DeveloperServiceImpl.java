package com.devconnect.service.impl;

import com.devconnect.model.Developer;
import com.devconnect.model.Skill;
import com.devconnect.repository.DeveloperRepository;
import com.devconnect.repository.SkillRepository;
import com.devconnect.service.DeveloperService;
import com.devconnect.util.DevConnectMetrics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {

    private static final int MAX_SKILLS = 10;

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;
    private final DevConnectMetrics metrics;

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            SkillRepository skillRepository,
            DevConnectMetrics metrics) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
        this.metrics = metrics;
    }

    @Override
    public List<Developer> getAllDevelopers() {
        metrics.incrementAndGet();
        // Solves N+1 query problem using JOIN FETCH (TICKET-017)
        return developerRepository.findAllWithSkills();
    }

    @Override
    public Optional<Developer> getDeveloperById(Long id) {
        metrics.incrementAndGet();
        return developerRepository.findWithSkillsById(id);
    }

    @Override
    @Transactional
    public Developer createDeveloper(Developer developer) {
        return createDeveloper(developer, null);
    }

    @Override
    @Transactional
    public Developer createDeveloper(Developer developer, List<Long> skillIds) {
        metrics.incrementAndGet();

        if (developerRepository.findByEmailIgnoreCase(developer.getEmail()).isPresent()) {
            throw new RuntimeException("Email already registered: " + developer.getEmail());
        }

        if (skillIds != null && !skillIds.isEmpty()) {
            List<Skill> skills = skillRepository.findAllById(skillIds);
            developer.setSkills(new ArrayList<>(skills));
        } else if (developer.getSkills() == null) {
            developer.setSkills(new ArrayList<>());
        }

        if (developer.getSkills().size() > MAX_SKILLS) {
            throw new RuntimeException("Cannot have more than 10 skills");
        }

        return developerRepository.save(developer);
    }

    @Override
    @Transactional
    public Developer addSkillsToDeveloper(Long developerId, List<Long> skillIds) {
        metrics.incrementAndGet();

        Developer developer = developerRepository.findWithSkillsById(developerId)
            .orElseThrow(() -> new RuntimeException("Developer not found: " + developerId));

        List<Skill> skills = skillRepository.findAllById(skillIds);
        for (Skill skill : skills) {
            if (developer.getSkills().stream().noneMatch(s -> s.getId().equals(skill.getId()))) {
                developer.getSkills().add(skill);
            }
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

        Developer existing = developerRepository.findWithSkillsById(id)
            .orElseThrow(() -> new RuntimeException("Developer not found: " + id));

        existing.setName(updatedDeveloper.getName());
        existing.setEmail(updatedDeveloper.getEmail());
        existing.setBio(updatedDeveloper.getBio());
        existing.setGithubUrl(updatedDeveloper.getGithubUrl());
        existing.setLinkedinUrl(updatedDeveloper.getLinkedinUrl());

        if (updatedDeveloper.getSkills() != null) {
            if (updatedDeveloper.getSkills().size() > MAX_SKILLS) {
                throw new RuntimeException("Cannot have more than 10 skills");
            }
            existing.setSkills(updatedDeveloper.getSkills());
        }

        return developerRepository.save(existing);
    }

    @Override
    @Transactional
    public Developer patchDeveloper(Long id, Map<String, Object> updates) {
        metrics.incrementAndGet();

        Developer developer = developerRepository.findWithSkillsById(id)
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
            return developerRepository.findAllWithSkills();
        }
        return developerRepository.findBySkillName(skill);
    }

    @Override
    public List<Developer> searchByName(String name) {
        metrics.incrementAndGet();

        if (name == null || name.isBlank()) {
            return developerRepository.findAllWithSkills();
        }
        return developerRepository.findByNameContainingIgnoreCase(name);
    }
}
