package com.devconnect.service.impl;

import com.devconnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.dto.developer.DeveloperResponse;
import com.devconnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.exception.BadRequestException;
import com.devconnect.exception.DuplicateResourceException;
import com.devconnect.exception.ResourceNotFoundException;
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
import java.util.stream.Collectors;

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
    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        metrics.incrementAndGet();

        if (developerRepository.findByEmailIgnoreCase(request.getEmail()).isPresent()) {
            throw new DuplicateResourceException(
                "A developer with email '" + request.getEmail() + "' already exists"
            );
        }

        Developer developer = new Developer();
        developer.setName(request.getName());
        developer.setEmail(request.getEmail());
        developer.setBio(request.getBio());
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGithubUsername(request.getGithubUsername());
        developer.setLinkedinUrl(request.getLinkedinUrl());

        if (request.getSkillIds() != null && !request.getSkillIds().isEmpty()) {
            developer.setSkills(resolveSkills(request.getSkillIds()));
        }

        Developer saved = developerRepository.save(developer);
        return DeveloperResponse.from(saved);
    }

    @Override
    public List<DeveloperResponse> getAllDevelopers() {
        metrics.incrementAndGet();
        return developerRepository.findAllWithSkills()
                .stream()
                .map(DeveloperResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    public DeveloperResponse getDeveloperById(Long id) {
        metrics.incrementAndGet();
        Developer developer = developerRepository.findWithSkillsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + id));
        return DeveloperResponse.from(developer);
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long id, UpdateDeveloperRequest request) {
        metrics.incrementAndGet();

        Developer developer = developerRepository.findWithSkillsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + id));

        if (!request.getEmail().equalsIgnoreCase(developer.getEmail())
                && developerRepository.findByEmailIgnoreCase(request.getEmail()).isPresent()) {
            throw new DuplicateResourceException(
                "A developer with email '" + request.getEmail() + "' already exists"
            );
        }

        // Full update (PUT): replace all user-editable fields; clear omitted optional fields
        developer.setName(request.getName());
        developer.setEmail(request.getEmail());
        developer.setBio(request.getBio());
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGithubUsername(request.getGithubUsername());
        developer.setLinkedinUrl(request.getLinkedinUrl());

        if (request.getSkillIds() != null) {
            developer.setSkills(resolveSkills(request.getSkillIds()));
        } else {
            developer.setSkills(new ArrayList<>());
        }

        Developer saved = developerRepository.save(developer);
        return DeveloperResponse.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse patchDeveloper(Long id, PatchDeveloperRequest request) {
        metrics.incrementAndGet();

        Developer developer = developerRepository.findWithSkillsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + id));

        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw new BadRequestException("Name must not be blank");
            }
            developer.setName(request.getName());
        }
        if (request.getEmail() != null) {
            if (request.getEmail().isBlank()) {
                throw new BadRequestException("Email must not be blank");
            }
            if (!request.getEmail().equalsIgnoreCase(developer.getEmail())
                    && developerRepository.findByEmailIgnoreCase(request.getEmail()).isPresent()) {
                throw new DuplicateResourceException(
                    "A developer with email '" + request.getEmail() + "' already exists"
                );
            }
            developer.setEmail(request.getEmail());
        }
        if (request.getBio() != null) {
            developer.setBio(request.getBio());
        }
        if (request.getYearsOfExperience() != null) {
            developer.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getGithubUsername() != null) {
            developer.setGithubUsername(request.getGithubUsername());
        }
        if (request.getLinkedinUrl() != null) {
            developer.setLinkedinUrl(request.getLinkedinUrl());
        }
        if (request.getSkillIds() != null) {
            developer.setSkills(resolveSkills(request.getSkillIds()));
        }

        Developer saved = developerRepository.save(developer);
        return DeveloperResponse.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse addSkillsToDeveloper(Long developerId, List<Long> skillIds) {
        metrics.incrementAndGet();

        Developer developer = developerRepository.findWithSkillsById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));

        List<Skill> skills = resolveSkills(skillIds);
        for (Skill skill : skills) {
            if (developer.getSkills().stream().noneMatch(s -> s.getId().equals(skill.getId()))) {
                developer.getSkills().add(skill);
            }
        }

        if (developer.getSkills().size() > MAX_SKILLS) {
            throw new BadRequestException("Cannot have more than 10 skills");
        }

        Developer saved = developerRepository.save(developer);
        return DeveloperResponse.from(saved);
    }

    @Override
    @Transactional
    public void deleteDeveloper(Long id) {
        metrics.incrementAndGet();

        if (!developerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Developer not found with id: " + id);
        }
        developerRepository.deleteById(id);
    }

    @Override
    public List<DeveloperResponse> searchBySkill(String skill) {
        metrics.incrementAndGet();
        if (skill == null || skill.isBlank()) {
            return getAllDevelopers();
        }
        return developerRepository.findBySkillName(skill.trim())
                .stream()
                .map(DeveloperResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    public List<DeveloperResponse> searchByName(String name) {
        metrics.incrementAndGet();
        if (name == null || name.isBlank()) {
            return getAllDevelopers();
        }
        return developerRepository.findByNameContainingIgnoreCase(name.trim())
                .stream()
                .map(DeveloperResponse::from)
                .collect(Collectors.toList());
    }

    private List<Skill> resolveSkills(List<Long> skillIds) {
        List<Long> distinctIds = skillIds.stream().distinct().toList();
        if (distinctIds.size() > MAX_SKILLS) {
            throw new BadRequestException("Cannot have more than 10 skills");
        }
        List<Skill> skills = skillRepository.findAllById(distinctIds);
        if (skills.size() != distinctIds.size()) {
            throw new ResourceNotFoundException("One or more skill IDs were not found");
        }
        return new ArrayList<>(skills);
    }
}
