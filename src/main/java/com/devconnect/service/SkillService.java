package com.devconnect.service;

import com.devconnect.dto.skill.CreateSkillRequest;
import com.devconnect.dto.skill.SkillResponse;

import java.util.List;

public interface SkillService {
    SkillResponse addSkill(CreateSkillRequest request);
    List<SkillResponse> getAllSkills();
    void deleteSkill(Long id);
}
