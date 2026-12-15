package com.devconnect.controller;

import com.devconnect.model.Developer;
import com.devconnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * DeveloperController handles HTTP layer only.
 */
@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    @GetMapping
    public ResponseEntity<List<Developer>> getAllDevelopers(
            @RequestParam(required = false) String sort,
            @RequestParam(required = false, defaultValue = "asc") String order) {

        List<Developer> developers = developerService.getAllDevelopers();

        if ("name".equalsIgnoreCase(sort)) {
            Comparator<Developer> comparator = Comparator.comparing(
                Developer::getName,
                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)
            );
            if ("desc".equalsIgnoreCase(order)) {
                comparator = comparator.reversed();
            }
            developers.sort(comparator);
        }

        return ResponseEntity.ok(developers);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Developer> getDeveloperById(@PathVariable Long id) {
        return developerService.getDeveloperById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Developer> createDeveloper(
            @RequestBody Developer developer,
            @RequestParam(required = false) List<Long> skillIds) {
        Developer created = developerService.createDeveloper(developer, skillIds);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/{id}/skills")
    public ResponseEntity<Developer> addSkillsToDeveloper(
            @PathVariable Long id,
            @RequestBody List<Long> skillIds) {
        return ResponseEntity.ok(developerService.addSkillsToDeveloper(id, skillIds));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Developer> updateDeveloper(
            @PathVariable Long id,
            @RequestBody Developer developer) {
        Developer updated = developerService.updateDeveloper(id, developer);
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Developer> patchDeveloper(
            @PathVariable Long id,
            @RequestBody Map<String, Object> updates) {
        Developer updated = developerService.patchDeveloper(id, updates);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDeveloper(@PathVariable Long id) {
        developerService.deleteDeveloper(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public ResponseEntity<List<Developer>> search(
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) String name) {

        List<Developer> results;
        if (skill != null && !skill.isBlank()) {
            results = developerService.searchBySkill(skill);
        } else if (name != null && !name.isBlank()) {
            results = developerService.searchByName(name);
        } else {
            results = developerService.getAllDevelopers();
        }

        return ResponseEntity.ok(results);
    }
}
