package com.devconnect.controller;

import com.devconnect.model.Developer;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * DeveloperController handles all HTTP requests for developer profiles.
 *
 * NOTE: This controller currently contains business logic and data storage.
 * In Lecture 3, we will extract business logic into DeveloperService.
 * In Lecture 4, we will replace the in-memory store with a real database.
 */
@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    private final Map<Long, Developer> developerStore = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    /**
     * GET /api/v1/developers
     * Returns all developer profiles, optionally sorted by name.
     */
    @GetMapping
    public ResponseEntity<List<Developer>> getAllDevelopers(
            @RequestParam(required = false) String sort,
            @RequestParam(required = false, defaultValue = "asc") String order) {

        List<Developer> developers = new ArrayList<>(developerStore.values());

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

    /**
     * GET /api/v1/developers/{id}
     * Returns a single developer profile by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Developer> getDeveloperById(@PathVariable Long id) {
        Developer developer = developerStore.get(id);
        if (developer == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(developer);
    }

    /**
     * POST /api/v1/developers
     * Creates a new developer profile.
     */
    @PostMapping
    public ResponseEntity<Developer> createDeveloper(@RequestBody Developer developer) {
        boolean emailExists = developerStore.values().stream()
            .anyMatch(d -> d.getEmail() != null &&
                          d.getEmail().equalsIgnoreCase(developer.getEmail()));

        if (emailExists) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        long id = idCounter.getAndIncrement();
        developer.setId(id);
        developer.setCreatedAt(LocalDateTime.now());

        if (developer.getSkills() == null) {
            developer.setSkills(new ArrayList<>());
        }

        developerStore.put(id, developer);
        return ResponseEntity.status(HttpStatus.CREATED).body(developer);
    }

    /**
     * PUT /api/v1/developers/{id}
     * Replaces an entire developer profile.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Developer> updateDeveloper(
            @PathVariable Long id,
            @RequestBody Developer updatedDeveloper) {

        if (!developerStore.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }

        Developer existing = developerStore.get(id);
        updatedDeveloper.setId(id);
        updatedDeveloper.setCreatedAt(existing.getCreatedAt());

        if (updatedDeveloper.getSkills() == null) {
            updatedDeveloper.setSkills(new ArrayList<>());
        }

        developerStore.put(id, updatedDeveloper);
        return ResponseEntity.ok(updatedDeveloper);
    }

    /**
     * PATCH /api/v1/developers/{id}
     * Updates only the provided fields.
     */
    @PatchMapping("/{id}")
    public ResponseEntity<Developer> patchDeveloper(
            @PathVariable Long id,
            @RequestBody Map<String, Object> updates) {

        Developer developer = developerStore.get(id);
        if (developer == null) {
            return ResponseEntity.notFound().build();
        }

        if (updates.containsKey("name")) {
            developer.setName((String) updates.get("name"));
        }
        if (updates.containsKey("bio")) {
            developer.setBio((String) updates.get("bio"));
        }
        if (updates.containsKey("githubUrl")) {
            developer.setGithubUrl((String) updates.get("githubUrl"));
        }
        if (updates.containsKey("linkedinUrl")) {
            developer.setLinkedinUrl((String) updates.get("linkedinUrl"));
        }

        return ResponseEntity.ok(developer);
    }

    /**
     * DELETE /api/v1/developers/{id}
     * Deletes a developer profile.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDeveloper(@PathVariable Long id) {
        if (!developerStore.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }

        developerStore.remove(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * GET /api/v1/developers/search
     * Searches developers by skill and/or name.
     */
    @GetMapping("/search")
    public ResponseEntity<List<Developer>> searchDevelopers(
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) String name) {

        List<Developer> results = new ArrayList<>(developerStore.values());

        if (skill != null && !skill.isBlank()) {
            results = results.stream()
                .filter(d -> d.getSkills() != null &&
                             d.getSkills().stream()
                              .anyMatch(s -> s.equalsIgnoreCase(skill)))
                .collect(Collectors.toList());
        }

        if (name != null && !name.isBlank()) {
            String nameLower = name.toLowerCase();
            results = results.stream()
                .filter(d -> d.getName() != null &&
                             d.getName().toLowerCase().contains(nameLower))
                .collect(Collectors.toList());
        }

        return ResponseEntity.ok(results);
    }

    /**
     * GET /api/v1/developers/{id}/skills
     * Returns just the skills list for a developer.
     */
    @GetMapping("/{id}/skills")
    public ResponseEntity<List<String>> getDeveloperSkills(@PathVariable Long id) {
        Developer developer = developerStore.get(id);
        if (developer == null) {
            return ResponseEntity.notFound().build();
        }

        List<String> skills = developer.getSkills() != null
            ? developer.getSkills()
            : new ArrayList<>();

        return ResponseEntity.ok(skills);
    }

    /**
     * PATCH /api/v1/developers/{id}/skills (TICKET-004)
     * Completely replaces a developer's skill list.
     */
    @PatchMapping("/{id}/skills")
    public ResponseEntity<Developer> replaceDeveloperSkills(
            @PathVariable Long id,
            @RequestBody Map<String, List<String>> payload) {

        Developer developer = developerStore.get(id);
        if (developer == null) {
            return ResponseEntity.notFound().build();
        }

        List<String> skills = payload.get("skills");
        if (skills == null) {
            return ResponseEntity.badRequest().build();
        }

        developer.setSkills(new ArrayList<>(skills));
        return ResponseEntity.ok(developer);
    }

    /**
     * POST /api/v1/developers/{id}/skills (TICKET-005)
     * Adds a single skill without replacing existing ones.
     */
    @PostMapping("/{id}/skills")
    public ResponseEntity<Developer> addDeveloperSkill(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload) {

        Developer developer = developerStore.get(id);
        if (developer == null) {
            return ResponseEntity.notFound().build();
        }

        String skill = payload.get("skill");
        if (skill == null || skill.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        if (developer.getSkills() == null) {
            developer.setSkills(new ArrayList<>());
        }

        String trimmedSkill = skill.trim();
        boolean exists = developer.getSkills().stream()
            .anyMatch(s -> s.equalsIgnoreCase(trimmedSkill));
        if (exists) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        developer.getSkills().add(trimmedSkill);
        return ResponseEntity.ok(developer);
    }
}
