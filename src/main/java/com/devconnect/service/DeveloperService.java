package com.devconnect.service;

import com.devconnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.dto.developer.DeveloperResponse;
import com.devconnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.dto.developer.UpdateDeveloperRequest;

import java.util.List;

public interface DeveloperService {

    DeveloperResponse createDeveloper(CreateDeveloperRequest request);

    List<DeveloperResponse> getAllDevelopers();

    DeveloperResponse getDeveloperById(Long id);

    DeveloperResponse updateDeveloper(Long id, UpdateDeveloperRequest request);

    DeveloperResponse patchDeveloper(Long id, PatchDeveloperRequest request);

    DeveloperResponse addSkillsToDeveloper(Long developerId, List<Long> skillIds);

    void deleteDeveloper(Long id);

    List<DeveloperResponse> searchBySkill(String skill);

    List<DeveloperResponse> searchByName(String name);
}
