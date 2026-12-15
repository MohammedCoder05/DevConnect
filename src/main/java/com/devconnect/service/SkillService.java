package com.devconnect.service;

import com.devconnect.model.Skill;

import java.util.List;

public interface SkillService {
    Skill addSkill(String name, String category);
    List<Skill> getAllSkills();
    void deleteSkill(Long id);
}
