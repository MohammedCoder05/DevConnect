package com.devconnect.service.impl;

import com.devconnect.dto.skill.CreateSkillRequest;
import com.devconnect.dto.skill.SkillResponse;
import com.devconnect.exception.DuplicateResourceException;
import com.devconnect.exception.ResourceNotFoundException;
import com.devconnect.model.Skill;
import com.devconnect.repository.SkillRepository;
import com.devconnect.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepository;

    public SkillServiceImpl(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional
    public SkillResponse addSkill(CreateSkillRequest request) {
        String trimmedName = request.getName().trim();
        if (skillRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new DuplicateResourceException("Skill already exists: " + trimmedName);
        }

        Skill skill = new Skill();
        skill.setName(trimmedName);
        skill.setCategory(request.getCategory().trim());
        skill.setDescription(request.getDescription());

        return SkillResponse.from(skillRepository.save(skill));
    }

    @Override
    public List<SkillResponse> getAllSkills() {
        return skillRepository.findAll()
                .stream()
                .map(SkillResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteSkill(Long id) {
        if (!skillRepository.existsById(id)) {
            throw new ResourceNotFoundException("Skill not found with id: " + id);
        }
        skillRepository.deleteById(id);
    }
}
