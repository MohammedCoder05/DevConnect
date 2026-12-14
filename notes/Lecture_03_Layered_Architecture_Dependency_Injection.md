# Lecture 3: Layered Architecture and Dependency Injection
### DevConnect | Module 1 — Spring Boot Foundations

---

## 🎯 Learning Objectives

By the end of this lecture, you will be able to:
1. Explain why layered architecture is essential in backend systems
2. Define Inversion of Control and Dependency Injection
3. Use `@Service` and `@Component` to create Spring Beans
4. Apply constructor injection correctly
5. Refactor the DevConnect controller into a proper 3-layer architecture
6. Create a service interface and implementation pair

---

## 1. The Product Problem: The Growing Controller

Look at `DeveloperController` from Lecture 2. It is already 150+ lines and handles only ONE feature. It currently does everything:

- Receives HTTP requests ✓
- Validates business rules (duplicate email check) ✓
- Manages the in-memory store ✓
- Generates IDs ✓
- Returns HTTP responses ✓

Now imagine adding:
- Project management APIs
- Skill endorsement logic
- Join request workflows
- Notification triggers
- Profile view counting

All of that would pile into controllers. A single controller would grow to 1000+ lines. Testing individual rules becomes impossible. Reusing logic across different entry points becomes impossible. New team members spend days just understanding the file.

This is the **God Object anti-pattern** — one class that knows and does everything. The fix is **layered architecture**.

---

## 2. Layered Backend Architecture

### Definition

**Layered architecture** (also called n-tier architecture) is a structural pattern where an application is divided into distinct horizontal layers, each with a clearly defined responsibility and communication rules.

### The Three Layers in DevConnect

```
┌────────────────────────────────────────────────────┐
│            HTTP Request from Client                │
└────────────────────┬───────────────────────────────┘
                     │
┌────────────────────▼───────────────────────────────┐
│              Controller Layer                      │
│  - Parses HTTP request (path vars, body, params)   │
│  - Calls service methods                           │
│  - Formats HTTP response (status code, body)       │
│  - NO business logic, NO database access           │
└────────────────────┬───────────────────────────────┘
                     │ calls
┌────────────────────▼───────────────────────────────┐
│               Service Layer                        │
│  - Contains all business rules                     │
│  - Coordinates multiple operations                 │
│  - Makes decisions: "can this action happen?"      │
│  - NO HTTP knowledge, NO direct DB queries         │
└────────────────────┬───────────────────────────────┘
                     │ calls
┌────────────────────▼───────────────────────────────┐
│             Repository Layer                       │
│  - Reads and writes to the database                │
│  - Knows about SQL/JPA, knows nothing about HTTP   │
│  - Returns domain objects (entities)               │
└────────────────────┬───────────────────────────────┘
                     │
┌────────────────────▼───────────────────────────────┐
│                  Database                          │
└────────────────────────────────────────────────────┘
```

### Layer Communication Rules

- **Controllers** may call **Services** — NEVER repositories directly
- **Services** may call **Repositories** and other Services — NEVER controllers
- **Repositories** talk only to the database — NEVER call services
- Data flows **downward** through requests, **upward** through responses

### Why These Rules Matter

| Benefit | Explanation |
|---------|-------------|
| **Testability** | Test business logic (service) without starting HTTP or database |
| **Maintainability** | Each layer has one reason to change |
| **Reusability** | Multiple controllers can use the same service |
| **Replaceability** | Swap PostgreSQL for MongoDB by only changing the repository layer |
| **Clarity** | New engineers immediately understand where to look for any type of code |

---

## 3. Separation of Concerns

**Separation of Concerns (SoC)** is the principle that each part of a program should address a separate, well-defined concern. It is the fundamental principle behind layered architecture.

```
Controller concern: "How does an HTTP request get processed?"
Service concern:    "What are the business rules for this operation?"
Repository concern: "How does data get stored and retrieved?"
```

**Real-world analogy:** Think of a hospital. The reception desk (controller) handles patient intake and paperwork. The doctors (service) apply medical knowledge and make treatment decisions. The pharmacy (repository) knows where medicines are stored and retrieves them. Each role is specialized and does not overlap.

---

## 4. Inversion of Control (IoC)

### The Problem Without IoC

Without IoC, your objects create their own dependencies:

```java
// BAD: tight coupling
public class DeveloperController {
    
    // Creating the dependency yourself — tightly coupled
    private DeveloperService service = new DeveloperServiceImpl();
    
    // Problems:
    // 1. DeveloperController is hardwired to DeveloperServiceImpl
    // 2. Cannot swap for a different implementation (e.g., for testing)
    // 3. If DeveloperServiceImpl needs its own dependencies,
    //    DeveloperController needs to know about those too
    // 4. Every class that needs a service creates its own instance
    //    (no sharing, potential memory waste)
}
```

### Definition

**Inversion of Control (IoC)** is a design principle where the control of object creation and wiring is transferred from your code to a framework. Instead of your code calling a framework ("pull"), the framework calls your code ("push") and provides dependencies.

In traditional code: **You** create objects → **You** connect them → **You** manage their lifecycle.

With IoC: **Spring** creates objects → **Spring** connects them → **Spring** manages their lifecycle.

### The Spring IoC Container

The **ApplicationContext** is Spring's IoC container. It is responsible for:
1. Instantiating objects (beans)
2. Wiring them together based on their declared dependencies
3. Managing their lifecycle (initialization, destruction)

```
Spring scans your packages
    ↓
Finds classes annotated with @Component, @Service, @Repository, @Controller
    ↓
Creates one instance of each (singleton by default)
    ↓
Looks at each class's constructor parameters
    ↓
Finds the right bean for each parameter
    ↓
Wires them together (Dependency Injection)
    ↓
Application Context is ready — all beans connected
```

---

## 5. Dependency Injection

### Definition

**Dependency Injection (DI)** is the mechanism Spring uses to implement IoC. A class declares what it needs (its dependencies) through its constructor, and Spring provides those dependencies at runtime.

There are three types of injection. We use **constructor injection** exclusively.

### Constructor Injection (Recommended)

```java
@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;

    // Spring sees this constructor.
    // It looks for a bean of type DeveloperRepository.
    // It creates one and passes it in here.
    public DeveloperServiceImpl(DeveloperRepository developerRepository) {
        this.developerRepository = developerRepository;
    }
}
```

### Why Constructor Injection Over Field Injection?

**Field injection (avoid this):**
```java
@Service
public class DeveloperServiceImpl implements DeveloperService {
    
    @Autowired  // Injects via reflection — hidden magic
    private DeveloperRepository developerRepository;
    
    // Problems:
    // 1. Can't make field final — not immutable
    // 2. To test, you'd need Spring to run (or use @InjectMocks hack)
    // 3. Dependencies are hidden — not obvious from class interface
    // 4. Can't detect missing dependencies at compile time
}
```

**Constructor injection (correct):**
```java
@Service
public class DeveloperServiceImpl implements DeveloperService {
    
    private final DeveloperRepository developerRepository;
    
    public DeveloperServiceImpl(DeveloperRepository developerRepository) {
        this.developerRepository = developerRepository;
    }
    
    // Benefits:
    // 1. Field is final — immutable after construction
    // 2. Testable: pass a mock directly in the constructor
    // 3. Dependencies are explicit — visible from the constructor signature
    // 4. If DeveloperRepository is missing, the app fails at startup (not runtime)
}
```

> **Modern Spring Boot tip:** In Spring Boot 4.x+, if a class has exactly one constructor, Spring automatically uses it for injection — no `@Autowired` annotation needed.

---

## 6. Spring Bean Annotations

### What Is a Spring Bean?

A **Bean** is any object managed by the Spring IoC container. Spring creates it, stores it, wires it, and can destroy it. By default, beans are **singletons** — Spring creates ONE instance and shares it everywhere.

### Bean-Defining Annotations

| Annotation | Layer | Special Behavior |
|-----------|-------|-----------------|
| `@Component` | Any | Generic bean. Use when none of the below fit. |
| `@Service` | Business logic | No extra behavior, but semantically clear. |
| `@Repository` | Data access | Enables automatic exception translation (DataAccessException). |
| `@Controller` | Web layer | Enables request mapping. |
| `@RestController` | Web API layer | `@Controller + @ResponseBody`. |
| `@Configuration` | Config | Marks a class that can define `@Bean` methods. |

```java
// All four are equivalent for Spring's injection:
@Component
public class SkillValidator { ... }

@Service
public class DeveloperServiceImpl { ... }

@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> { ... }

@Controller
public class DeveloperController { ... }
```

Use the semantic annotations (`@Service`, `@Repository`) rather than the generic `@Component` — they communicate intent and enable specific Spring features.

---

## 7. Refactoring DevConnect: Creating the Service Layer

### Step 1: Create the Service Interface

Interfaces define the contract. Implementations provide the behavior. Using an interface lets you swap implementations (e.g., mock for tests, different strategy for A/B testing) without changing the controller.

**`src/main/java/com/devconnect/service/DeveloperService.java`**

```java
package com.devconnect.service;

import com.devconnect.model.Developer;

import java.util.List;
import java.util.Optional;

/**
 * DeveloperService defines the business operations for developer profiles.
 * The controller depends on this interface, not on any specific implementation.
 */
public interface DeveloperService {

    /**
     * Retrieves all developer profiles.
     */
    List<Developer> getAllDevelopers();

    /**
     * Retrieves a developer profile by ID.
     * Returns Optional.empty() if not found.
     */
    Optional<Developer> getDeveloperById(Long id);

    /**
     * Creates a new developer profile.
     * @throws DuplicateResourceException if email is already registered
     */
    Developer createDeveloper(Developer developer);

    /**
     * Fully replaces a developer profile.
     * @throws ResourceNotFoundException if developer does not exist
     */
    Developer updateDeveloper(Long id, Developer developer);

    /**
     * Deletes a developer profile.
     * @throws ResourceNotFoundException if developer does not exist
     */
    void deleteDeveloper(Long id);

    /**
     * Searches developers by skill (case-insensitive).
     */
    List<Developer> searchBySkill(String skill);

    /**
     * Searches developers by name fragment (case-insensitive).
     */
    List<Developer> searchByName(String name);
}
```

### Step 2: Implement the Service

**`src/main/java/com/devconnect/service/impl/DeveloperServiceImpl.java`**

```java
package com.devconnect.service.impl;

import com.devconnect.model.Developer;
import com.devconnect.service.DeveloperService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * DeveloperServiceImpl implements all business logic for developer profiles.
 *
 * This class:
 * - Enforces business rules (duplicate email prevention)
 * - Manages the in-memory data store (temporary — replaced by JPA in Lecture 4)
 * - Has NO knowledge of HTTP (no HttpServletRequest, no ResponseEntity)
 */
@Service  // ← Registers this class as a Spring bean in the service layer
public class DeveloperServiceImpl implements DeveloperService {

    // Temporary in-memory store — replaced by JPA in Lecture 4
    private final Map<Long, Developer> developerStore = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    @Override
    public List<Developer> getAllDevelopers() {
        return new ArrayList<>(developerStore.values());
    }

    @Override
    public Optional<Developer> getDeveloperById(Long id) {
        return Optional.ofNullable(developerStore.get(id));
    }

    @Override
    public Developer createDeveloper(Developer developer) {
        // Business Rule 1: Email must be unique
        boolean emailTaken = developerStore.values().stream()
            .anyMatch(d -> d.getEmail() != null &&
                          d.getEmail().equalsIgnoreCase(developer.getEmail()));

        if (emailTaken) {
            // We throw a RuntimeException for now.
            // In Lecture 7, we will create proper custom exceptions.
            throw new RuntimeException("Email already registered: " + developer.getEmail());
        }

        // Business Rule 2: Skills list should never be null
        if (developer.getSkills() == null) {
            developer.setSkills(new ArrayList<>());
        }

        // Assign ID and creation timestamp
        developer.setId(idCounter.getAndIncrement());
        developer.setCreatedAt(LocalDateTime.now());

        developerStore.put(developer.getId(), developer);
        return developer;
    }

    @Override
    public Developer updateDeveloper(Long id, Developer updatedDeveloper) {
        if (!developerStore.containsKey(id)) {
            throw new RuntimeException("Developer not found with id: " + id);
        }

        Developer existing = developerStore.get(id);

        // Preserve immutable fields
        updatedDeveloper.setId(id);
        updatedDeveloper.setCreatedAt(existing.getCreatedAt());

        developerStore.put(id, updatedDeveloper);
        return updatedDeveloper;
    }

    @Override
    public void deleteDeveloper(Long id) {
        if (!developerStore.containsKey(id)) {
            throw new RuntimeException("Developer not found with id: " + id);
        }
        developerStore.remove(id);
    }

    @Override
    public List<Developer> searchBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return getAllDevelopers();
        }
        return developerStore.values().stream()
            .filter(d -> d.getSkills() != null &&
                         d.getSkills().stream()
                          .anyMatch(s -> s.equalsIgnoreCase(skill)))
            .collect(Collectors.toList());
    }

    @Override
    public List<Developer> searchByName(String name) {
        if (name == null || name.isBlank()) {
            return getAllDevelopers();
        }
        String nameLower = name.toLowerCase();
        return developerStore.values().stream()
            .filter(d -> d.getName() != null &&
                         d.getName().toLowerCase().contains(nameLower))
            .collect(Collectors.toList());
    }
}
```

### Step 3: Refactor the Controller

The refactored controller is dramatically simpler. It only handles HTTP:

**`src/main/java/com/devconnect/controller/DeveloperController.java`**

```java
package com.devconnect.controller;

import com.devconnect.model.Developer;
import com.devconnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * DeveloperController handles HTTP layer only.
 * All business logic lives in DeveloperService.
 *
 * Controller responsibilities:
 *   1. Parse request data (path variables, request body, query params)
 *   2. Call the appropriate service method
 *   3. Map service results to HTTP responses (status codes, body)
 *   4. Handle exceptions from the service layer (in Lecture 7)
 */
@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    // ─── Dependency Injection ──────────────────────────────────────
    // We depend on the INTERFACE, not the implementation.
    // Spring will inject DeveloperServiceImpl because it's the only
    // class that implements DeveloperService and is annotated @Service.
    private final DeveloperService developerService;

    // Constructor injection — Spring calls this and provides the bean
    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    // ─── GET All ──────────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<List<Developer>> getAllDevelopers() {
        return ResponseEntity.ok(developerService.getAllDevelopers());
    }

    // ─── GET by ID ────────────────────────────────────────────────

    @GetMapping("/{id}")
    public ResponseEntity<Developer> getDeveloperById(@PathVariable Long id) {
        return developerService.getDeveloperById(id)
            .map(ResponseEntity::ok)            // if found → 200 OK
            .orElse(ResponseEntity.notFound().build()); // if empty → 404
    }

    // ─── POST Create ──────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<Developer> createDeveloper(@RequestBody Developer developer) {
        // Note: RuntimeException from service becomes 500. We fix this in Lecture 7.
        Developer created = developerService.createDeveloper(developer);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // ─── PUT Update ───────────────────────────────────────────────

    @PutMapping("/{id}")
    public ResponseEntity<Developer> updateDeveloper(
            @PathVariable Long id,
            @RequestBody Developer developer) {
        Developer updated = developerService.updateDeveloper(id, developer);
        return ResponseEntity.ok(updated);
    }

    // ─── DELETE ───────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDeveloper(@PathVariable Long id) {
        developerService.deleteDeveloper(id);
        return ResponseEntity.noContent().build();
    }

    // ─── GET Search ───────────────────────────────────────────────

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
```

---

## 8. Spring Bean Lifecycle

Understanding how Spring manages beans is crucial for avoiding common mistakes.

### Singleton Scope (Default)

Spring creates exactly **one instance** of each bean and shares it across the entire application:

```
Application starts
    ↓
Spring creates ONE DeveloperServiceImpl instance
Spring creates ONE DeveloperController instance and injects the DeveloperServiceImpl into it
    ↓
100 HTTP requests arrive simultaneously
    ↓
All 100 requests use the SAME DeveloperController instance
All 100 requests use the SAME DeveloperServiceImpl instance
    ↓
Application shuts down — beans are destroyed
```

**Implication:** Beans must be **stateless** (or use thread-safe data structures). If your service has a field like `private int requestCount`, it will be shared across all threads — a race condition.

Our temporary `ConcurrentHashMap` is safe because `ConcurrentHashMap` is designed for concurrent access. When we switch to JPA in Lecture 4, the database handles concurrency for us.

### Bean Initialization Sequence

```
1. Spring finds @Service class DeveloperServiceImpl
2. Spring checks its constructor: DeveloperServiceImpl()
   → No parameters: create immediately
   → Has parameters: find beans for each parameter first

3. Spring finds @RestController class DeveloperController
4. Checks constructor: DeveloperController(DeveloperService)
   → Needs a DeveloperService bean
   → Found: DeveloperServiceImpl (implements DeveloperService)
   → Inject it

5. All beans wired → ApplicationContext ready
6. Tomcat starts
```

---

## 9. The Optional Pattern

Notice how `getDeveloperById` returns `Optional<Developer>`:

```java
// Service returns Optional — explicitly says "this might not exist"
Optional<Developer> getDeveloperById(Long id);
```

**`Optional<T>`** is a Java container that either holds a value or is empty. It forces callers to explicitly handle the "not found" case instead of getting a NullPointerException.

```java
// Controller handles Optional elegantly:
return developerService.getDeveloperById(id)
    .map(ResponseEntity::ok)                    // if present: wrap in 200 OK
    .orElse(ResponseEntity.notFound().build()); // if empty: return 404

// The longer way to understand what .map() is doing:
Optional<Developer> maybeDevloper = developerService.getDeveloperById(id);
if (maybeDeveloper.isPresent()) {
    return ResponseEntity.ok(maybeDeveloper.get());
} else {
    return ResponseEntity.notFound().build();
}
```

---

## 10. Adding the Project Service (Extending DevConnect)

To demonstrate layered architecture with a second feature, let's also build the Project service structure.

**`src/main/java/com/devconnect/model/Project.java`**

```java
package com.devconnect.model;

import java.time.LocalDateTime;
import java.util.List;

public class Project {
    private Long id;
    private String title;
    private String description;
    private List<String> techStack;
    private Long ownerId;          // references a Developer by ID
    private String status;         // "OPEN", "IN_PROGRESS", "COMPLETED"
    private LocalDateTime createdAt;

    // Constructors, getters, setters...
    public Project() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getTechStack() { return techStack; }
    public void setTechStack(List<String> techStack) { this.techStack = techStack; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
```

**`src/main/java/com/devconnect/service/ProjectService.java`**

```java
package com.devconnect.service;

import com.devconnect.model.Project;
import java.util.List;
import java.util.Optional;

public interface ProjectService {
    List<Project> getAllProjects();
    Optional<Project> getProjectById(Long id);
    Project createProject(Project project);
    void deleteProject(Long id);
}
```

**`src/main/java/com/devconnect/service/impl/ProjectServiceImpl.java`**

```java
package com.devconnect.service.impl;

import com.devconnect.model.Project;
import com.devconnect.service.ProjectService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final Map<Long, Project> projectStore = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    @Override
    public List<Project> getAllProjects() {
        return new ArrayList<>(projectStore.values());
    }

    @Override
    public Optional<Project> getProjectById(Long id) {
        return Optional.ofNullable(projectStore.get(id));
    }

    @Override
    public Project createProject(Project project) {
        if (project.getTitle() == null || project.getTitle().isBlank()) {
            throw new RuntimeException("Project title is required");
        }
        project.setId(idCounter.getAndIncrement());
        project.setStatus("OPEN");
        project.setCreatedAt(LocalDateTime.now());
        projectStore.put(project.getId(), project);
        return project;
    }

    @Override
    public void deleteProject(Long id) {
        if (!projectStore.containsKey(id)) {
            throw new RuntimeException("Project not found: " + id);
        }
        projectStore.remove(id);
    }
}
```

**`src/main/java/com/devconnect/controller/ProjectController.java`**

```java
package com.devconnect.controller;

import com.devconnect.model.Project;
import com.devconnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public ResponseEntity<List<Project>> getAllProjects() {
        return ResponseEntity.ok(projectService.getAllProjects());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Project> getProjectById(@PathVariable Long id) {
        return projectService.getProjectById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Project> createProject(@RequestBody Project project) {
        Project created = projectService.createProject(project);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.noContent().build();
    }
}
```

---

## 11. Common Mistakes

### Mistake 1: Using `new` to create a service

```java
// WRONG: bypasses Spring entirely
@RestController
public class DeveloperController {
    private DeveloperService service = new DeveloperServiceImpl();
    // Spring cannot inject repositories into this manually created instance
    // Transactional behavior will not work
    // Cannot mock for testing
}

// CORRECT: constructor injection
public DeveloperController(DeveloperService developerService) {
    this.developerService = developerService;
}
```

### Mistake 2: Circular dependency

```java
// ServiceA depends on ServiceB
@Service
public class ServiceA {
    public ServiceA(ServiceB b) { ... }
}

// ServiceB depends on ServiceA — CIRCULAR!
@Service
public class ServiceB {
    public ServiceB(ServiceA a) { ... }
}

// Spring cannot create either bean first — application fails to start:
// "The dependencies of some of the beans form a cycle"

// FIX: extract the shared functionality into a third ServiceC that neither depends on
```

### Mistake 3: Putting business logic in the controller

```java
// WRONG: business logic in controller
@PostMapping
public ResponseEntity<Developer> create(@RequestBody Developer developer) {
    // This validation belongs in the service!
    if (developer.getSkills().size() > 10) {
        return ResponseEntity.badRequest().build();
    }
    // ...
}

// CORRECT: controller delegates, service validates
@PostMapping
public ResponseEntity<Developer> create(@RequestBody Developer developer) {
    Developer created = developerService.createDeveloper(developer); // service validates
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
}
```

### Mistake 4: Returning the entity directly when the interface says Optional

```java
// WRONG: service method signature says Optional<Developer>
// but you return developer directly — compiler error
@Override
public Optional<Developer> getDeveloperById(Long id) {
    Developer developer = developerStore.get(id);
    return developer; // Compiler error: cannot convert Developer to Optional<Developer>
}

// CORRECT:
return Optional.ofNullable(developer);
// or:
return Optional.of(developer); // throws NullPointerException if developer is null!
// Always use ofNullable when the value might be null
```

---

## 12. What We Built

After this lecture, DevConnect has a proper 3-layer architecture:

- `DeveloperController` handles HTTP only (20-30 lines per method)
- `DeveloperServiceImpl` owns all business logic (isolated, testable)
- `ProjectController` and `ProjectServiceImpl` follow the same pattern
- Constructor injection wires everything together via Spring IoC

The in-memory storage problem still exists — but now business logic is in the right place to cleanly adopt a database in Lecture 4.

---

## 📝 Assignment — Feature Tickets

### Required
**TICKET-007:** Create `SkillService` interface with methods: `addSkill(String name)`, `getAllSkills()`, `deleteSkill(Long id)`. Implement `SkillServiceImpl` using an in-memory store. Create `SkillController` and wire it using constructor injection.

**TICKET-008:** Add a business rule to `DeveloperServiceImpl.createDeveloper()`: if `developer.getSkills().size() > 10`, throw a `RuntimeException` with message "Cannot have more than 10 skills".

### Stretch Goal
**TICKET-009:** Create a `DevConnectMetrics` `@Component` that tracks a counter of total API calls. Inject it into `DeveloperServiceImpl` and increment it in every method. Add `GET /api/v1/metrics` in a `MetricsController` that returns the count.

---

## 📚 Definitions Summary

| Term | Definition |
|------|-----------|
| **Layered Architecture** | Structural pattern dividing an app into Controller, Service, and Repository layers |
| **Separation of Concerns** | Each part of code handles one well-defined responsibility |
| **IoC (Inversion of Control)** | Spring, not your code, creates and wires objects |
| **DI (Dependency Injection)** | A class receives its dependencies from outside (via constructor) rather than creating them |
| **Spring Bean** | Any object managed by the Spring IoC container |
| **Singleton** | Spring's default bean scope: one instance per application context |
| **ApplicationContext** | Spring's IoC container that holds all beans |
| **`@Service`** | Marks a class as a service-layer Spring bean |
| **`@Component`** | Marks a generic Spring-managed bean |
| **Constructor Injection** | Dependencies declared as constructor parameters — Spring provides them |
| **`Optional<T>`** | Java container that explicitly represents a value that may or may not be present |
