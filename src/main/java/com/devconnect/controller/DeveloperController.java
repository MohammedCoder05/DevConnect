package com.devconnect.controller;

import com.devconnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.dto.developer.DeveloperResponse;
import com.devconnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.dto.project.ProjectResponse;
import com.devconnect.service.DeveloperService;
import com.devconnect.service.ProjectService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Comparator;
import java.util.List;

/**
 * REST controller for Developer resources in DevConnect.
 */
@Validated
@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    private final DeveloperService developerService;
    private final ProjectService projectService;

    public DeveloperController(
            DeveloperService developerService,
            ProjectService projectService) {
        this.developerService = developerService;
        this.projectService = projectService;
    }

    @PostMapping
    public ResponseEntity<DeveloperResponse> createDeveloper(
            @Valid @RequestBody CreateDeveloperRequest request) {
        DeveloperResponse response = developerService.createDeveloper(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<DeveloperResponse>> getAllDevelopers(
            @RequestParam(required = false) String sort,
            @RequestParam(required = false, defaultValue = "asc") String order) {

        List<DeveloperResponse> developers = developerService.getAllDevelopers();

        if ("name".equalsIgnoreCase(sort)) {
            Comparator<DeveloperResponse> comparator = Comparator.comparing(
                DeveloperResponse::getName,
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
    public ResponseEntity<DeveloperResponse> getDeveloperById(
            @Positive(message = "Developer ID must be positive") @PathVariable Long id) {
        return ResponseEntity.ok(developerService.getDeveloperById(id));
    }

    @GetMapping("/{id}/projects")
    public ResponseEntity<List<ProjectResponse>> getProjectsForDeveloper(
            @Positive(message = "Developer ID must be positive") @PathVariable Long id) {
        return ResponseEntity.ok(projectService.getProjectsByDeveloperId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DeveloperResponse> updateDeveloper(
            @Positive(message = "Developer ID must be positive") @PathVariable Long id,
            @Valid @RequestBody UpdateDeveloperRequest request) {
        return ResponseEntity.ok(developerService.updateDeveloper(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<DeveloperResponse> patchDeveloper(
            @Positive(message = "Developer ID must be positive") @PathVariable Long id,
            @Valid @RequestBody PatchDeveloperRequest request) {
        return ResponseEntity.ok(developerService.patchDeveloper(id, request));
    }

    @PostMapping("/{id}/skills")
    public ResponseEntity<DeveloperResponse> addSkillsToDeveloper(
            @Positive(message = "Developer ID must be positive") @PathVariable Long id,
            @NotEmpty(message = "Skill IDs must not be empty")
            @RequestBody List<@NotNull @Positive Long> skillIds) {
        return ResponseEntity.ok(developerService.addSkillsToDeveloper(id, skillIds));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDeveloper(
            @Positive(message = "Developer ID must be positive") @PathVariable Long id) {
        developerService.deleteDeveloper(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public ResponseEntity<List<DeveloperResponse>> search(
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) String name) {

        List<DeveloperResponse> results;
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
