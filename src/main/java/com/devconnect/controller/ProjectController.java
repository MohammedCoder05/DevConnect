package com.devconnect.controller;

import com.devconnect.dto.project.CreateProjectRequest;
import com.devconnect.dto.project.PatchProjectRequest;
import com.devconnect.dto.project.ProjectApplicationRequest;
import com.devconnect.dto.project.ProjectResponse;
import com.devconnect.dto.project.UpdateProjectRequest;
import com.devconnect.service.ProjectService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for Project resources in DevConnect.
 */
@Validated
@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(
            @Valid @RequestBody CreateProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(projectService.createProject(request));
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getAllProjects() {
        return ResponseEntity.ok(projectService.getAllProjects());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getProjectById(
            @Positive(message = "Project ID must be positive") @PathVariable Long id) {
        return ResponseEntity.ok(projectService.getProjectById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProjectResponse> updateProject(
            @Positive(message = "Project ID must be positive") @PathVariable Long id,
            @Valid @RequestBody UpdateProjectRequest request) {
        return ResponseEntity.ok(projectService.updateProject(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProjectResponse> patchProject(
            @Positive(message = "Project ID must be positive") @PathVariable Long id,
            @Valid @RequestBody PatchProjectRequest request) {
        return ResponseEntity.ok(projectService.patchProject(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<List<ProjectResponse>> searchProjects(
            @RequestParam(required = false) String skill) {
        return ResponseEntity.ok(projectService.searchBySkill(skill));
    }

    @GetMapping("/developer/{developerId}")
    public ResponseEntity<List<ProjectResponse>> getProjectsByDeveloper(
            @Positive(message = "Developer ID must be positive") @PathVariable Long developerId) {
        return ResponseEntity.ok(projectService.getProjectsByDeveloperId(developerId));
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<List<ProjectResponse.MemberSummary>> getProjectMembers(
            @Positive(message = "Project ID must be positive") @PathVariable Long id) {
        return ResponseEntity.ok(projectService.getProjectMembers(id));
    }

    @PostMapping("/{projectId}/apply")
    public ResponseEntity<ProjectResponse.MemberSummary> applyToProject(
            @Positive(message = "Project ID must be positive") @PathVariable Long projectId,
            @Valid @RequestBody ProjectApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(projectService.applyToProject(projectId, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProject(
            @Positive(message = "Project ID must be positive") @PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.noContent().build();
    }
}
