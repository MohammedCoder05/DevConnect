package com.devconnect.service;

import com.devconnect.model.Developer;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DeveloperService defines the business operations for developer profiles.
 */
public interface DeveloperService {

    List<Developer> getAllDevelopers();

    Optional<Developer> getDeveloperById(Long id);

    Developer createDeveloper(Developer developer);

    Developer createDeveloper(Developer developer, List<Long> skillIds);

    Developer addSkillsToDeveloper(Long developerId, List<Long> skillIds);

    Developer updateDeveloper(Long id, Developer developer);

    Developer patchDeveloper(Long id, Map<String, Object> updates);

    void deleteDeveloper(Long id);

    List<Developer> searchBySkill(String skill);

    List<Developer> searchByName(String name);
}
