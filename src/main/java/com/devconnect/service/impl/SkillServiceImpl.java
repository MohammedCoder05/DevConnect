package com.devconnect.service.impl;

import com.devconnect.model.Skill;
import com.devconnect.repository.SkillRepository;
import com.devconnect.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepository;

    public SkillServiceImpl(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional
    public Skill addSkill(String name, String category) {
        if (name == null || name.isBlank()) {
            throw new RuntimeException("Skill name is required");
        }
        String trimmed = name.trim();
        if (skillRepository.existsByNameIgnoreCase(trimmed)) {
            throw new RuntimeException("Skill already exists: " + trimmed);
        }
        Skill skill = new Skill(trimmed, category);
        return skillRepository.save(skill);
    }

    @Override
    public List<Skill> getAllSkills() {
        return skillRepository.findAll();
    }

    @Override
    @Transactional
    public void deleteSkill(Long id) {
        if (!skillRepository.existsById(id)) {
            throw new RuntimeException("Skill not found with id: " + id);
        }
        skillRepository.deleteById(id);
    }
}
