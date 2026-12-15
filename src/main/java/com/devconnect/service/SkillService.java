package com.devconnect.service;

import com.devconnect.model.Skill;

import java.util.List;

public interface SkillService {
    Skill addSkill(String name);
    List<Skill> getAllSkills();
    void deleteSkill(Long id);
}
