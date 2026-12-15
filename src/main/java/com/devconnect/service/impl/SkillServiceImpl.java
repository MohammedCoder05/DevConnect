package com.devconnect.service.impl;

import com.devconnect.model.Skill;
import com.devconnect.service.SkillService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class SkillServiceImpl implements SkillService {

    private final Map<Long, Skill> skillStore = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    @Override
    public Skill addSkill(String name) {
        if (name == null || name.isBlank()) {
            throw new RuntimeException("Skill name is required");
        }
        String trimmed = name.trim();
        boolean exists = skillStore.values().stream()
            .anyMatch(s -> s.getName().equalsIgnoreCase(trimmed));
        if (exists) {
            throw new RuntimeException("Skill already exists: " + trimmed);
        }

        Skill skill = new Skill(idCounter.getAndIncrement(), trimmed);
        skillStore.put(skill.getId(), skill);
        return skill;
    }

    @Override
    public List<Skill> getAllSkills() {
        return new ArrayList<>(skillStore.values());
    }

    @Override
    public void deleteSkill(Long id) {
        if (!skillStore.containsKey(id)) {
            throw new RuntimeException("Skill not found with id: " + id);
        }
        skillStore.remove(id);
    }
}
