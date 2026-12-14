# Lecture 6: DTOs, Validation, and API Contracts

---

## Objectives

By the end of this lecture, you will be able to:

1. Explain why exposing JPA entities directly through REST APIs is dangerous and produces fragile systems.
2. Define the Data Transfer Object (DTO) pattern and distinguish between Request DTOs and Response DTOs.
3. Implement `CreateDeveloperRequest`, `UpdateDeveloperRequest`, and `DeveloperResponse` DTOs specific to the DevConnect platform.
4. Use static factory methods to map between entities and response DTOs.
5. Add the `spring-boot-starter-validation` dependency and apply Bean Validation annotations to request DTOs.
6. Use `@Valid` on controller method parameters to trigger constraint validation automatically.
7. Implement `CreateProjectRequest` and `ProjectResponse` DTOs and update all controller and service methods accordingly.
8. Describe what `MethodArgumentNotValidException` is, when Spring throws it, and what HTTP status code it produces.

---

## Section 1: The Product Problem — Garbage In, Sensitive Data Out

### 1.1 What Is Breaking on DevConnect Right Now

DevConnect has been live in its internal staging environment for two weeks. The QA team and the frontend engineers have filed three categories of bug reports, all of which point to the same root problem: **the API has no boundaries**.

**Bug Report #1 — Invalid Data Reaches the Database**

A developer on the test team registered a profile with the following payload:

```json
{
  "name": "",
  "email": "not-an-email",
  "bio": "Lorem ipsum... [10,247 characters] ...",
  "yearsOfExperience": -5
}
```

The request succeeded with `201 Created`. The database now contains a row with an empty name, a malformed email string, a bio that exceeds the column width and caused a Hibernate truncation warning, and a negative integer for years of experience. Every downstream query that renders this developer's card on the frontend either crashes or produces a blank card.

**Bug Report #2 — Internal Structure Is Exposed to Clients**

When a frontend developer calls `GET /api/developers/1`, the response includes every field that Hibernate tracks: `@Version` fields used for optimistic locking, `createdAt` and `updatedAt` timestamps that are internal bookkeeping columns, and — most critically — the full `projects` collection as a nested list, which in turn contains `members`, which in turn contains back-references to `developer`, causing an infinite recursion that Jackson cannot serialize and throws a `StackOverflowError`.

**Bug Report #3 — Adding Columns Breaks Clients**

When a developer on the backend team added a `passwordHash` field to the `Developer` entity for an upcoming authentication feature, the field immediately appeared in every `GET /api/developers` response. The frontend team had no warning. Client code that iterated over the keys of the developer object broke because it was not expecting the new field.

### 1.2 The Diagnosis

All three bugs have the same root cause: the controller layers are returning and accepting raw JPA entity objects. The JPA entity is an internal persistence model. It belongs to the database layer. Passing it directly through your API surface couples your database schema to your HTTP contract. Every change to the schema is a breaking change to every client.

The fix has two parts:

1. **Request DTOs** — dedicated objects that describe what data the client is allowed to send. They carry validation annotations so Spring rejects invalid data before it reaches the service or the database.
2. **Response DTOs** — dedicated objects that describe what data the server chooses to expose. They are shaped for client consumption and are decoupled from the entity model.

This is the **DTO pattern**, and it is not optional in production systems. It is a foundational discipline.

---

## Section 2: Why Exposing JPA Entities Directly Is Dangerous

Before writing the fix, you need to understand the problem deeply enough to explain it to a colleague. There are three distinct reasons why returning a JPA entity from a REST controller is harmful.

### 2.1 Reason 1 — Tight Coupling Between Database Schema and API Contract

A JPA entity is annotated with persistence metadata: `@Table`, `@Column`, `@JoinColumn`, `@ManyToMany`, and so on. These annotations exist to tell Hibernate how to map the object to a relational table. They are an implementation detail of the persistence layer.

When you return this entity from a controller, you are making a binding promise to every client: "The fields in this entity, exactly as they are named and typed right now, are the contract you should code against." The moment you rename a column, add a field for a new feature, or change a relationship from eager to lazy, you have broken every client that is talking to this endpoint — even if those changes were purely internal.

In a microservices or mobile-app context, you may have five teams coding against your API. Coupling your schema to your API means five teams need to be notified and deploy new code every time you change a Hibernate annotation. This is operationally catastrophic.

**With DTOs**, the internal entity is free to change. You only update the mapping logic in the DTO. As long as the DTO's shape is stable, clients are unaffected.

### 2.2 Reason 2 — Security Leaks of Internal or Sensitive Fields

The JPA entity is the honest, complete representation of a database row. It may contain:

- Password hashes or salts (even if stored in a related table, lazy-loaded collections can still be traversed).
- Internal audit fields like `createdBy`, `lastModifiedBy`, `deletedAt` (for soft-delete patterns).
- Fields intended for admin use only, such as `suspensionReason` or `accountTier`.
- Optimistic locking version numbers that should never be client-visible.

If you return the entity directly, all of these fields are sent to the client. Even if you add `@JsonIgnore` to some fields, you are now using Jackson annotations to paper over what is fundamentally an architectural problem. More importantly, `@JsonIgnore` is easy to forget when adding new fields, and forgetting it creates a silent data leak.

**With Response DTOs**, the only fields a client sees are the fields you explicitly include in the DTO. Anything you do not map, does not exist from the client's perspective. Security is enforced by the shape of the object, not by remembering to annotate every sensitive field.

### 2.3 Reason 3 — Infinite Recursion Risk from Bidirectional Relationships

JPA entities frequently have bidirectional relationships. In DevConnect:

- A `Developer` has a list of `ProjectMember` objects.
- Each `ProjectMember` holds a reference back to the `Developer`.
- Each `ProjectMember` also holds a reference to a `Project`.
- Each `Project` has a list of `ProjectMember` objects.

When Jackson tries to serialize a `Developer` entity, it follows the `projectMembers` collection, serializes each `ProjectMember`, follows its `developer` reference back to the `Developer`, tries to serialize the `Developer` again, follows its `projectMembers` collection again, and recurses until the JVM stack overflows. The client receives a `500 Internal Server Error` and a stack trace.

You can apply `@JsonManagedReference` and `@JsonBackReference` or `@JsonIgnore` to break the cycle, but these are fragile workarounds. Adding a new relationship requires remembering to annotate both sides. Response DTOs eliminate the problem entirely: a DTO is a plain object with no JPA relationships, so Jackson serializes it trivially.

---

## Section 3: The Data Transfer Object Pattern

### 3.1 Definition

A **Data Transfer Object (DTO)** is a plain Java object (a POJO) whose sole purpose is to carry data across a process boundary. It has no behavior beyond what is needed to hold, validate, and expose data. It contains no JPA annotations, no persistence logic, and no business rules.

DTOs come in two flavors in REST API design:

- **Request DTO** — represents the data a client sends to the server in a `POST`, `PUT`, or `PATCH` request body. It carries validation annotations to enforce contracts on incoming data.
- **Response DTO** — represents the data the server returns to the client. It is shaped specifically for what the client needs to display or act on.

### 3.2 Why Two Separate Types?

A common beginner mistake is creating one DTO and using it for both input and output. This creates problems:

- The input DTO needs validation annotations (`@NotBlank`, `@Email`, etc.) that are meaningless on an output object.
- The output DTO might include a computed field like `fullMemberCount` that has no meaning as an input.
- The two shapes often differ: you might accept a `password` field on input but never return it on output.
- Separating them allows each to evolve independently.

### 3.3 Naming Convention

The following naming convention is used throughout the DevConnect codebase and is widely adopted in the Spring ecosystem:

| Type | Pattern | Example |
|---|---|---|
| Create request | `Create{Entity}Request` | `CreateDeveloperRequest` |
| Update request | `Update{Entity}Request` | `UpdateDeveloperRequest` |
| Response | `{Entity}Response` | `DeveloperResponse` |
| List response | `{Entity}ListResponse` | `DeveloperListResponse` (when needed) |

All DTOs live in a dedicated package: `com.devconnect.dto.developer`, `com.devconnect.dto.project`, and so on.

---

## Section 4: Adding Bean Validation to the Project

### 4.1 The Dependency

Spring Boot includes the Bean Validation API (JSR-380) specification, but the implementation — Hibernate Validator — must be added explicitly. Add the following to your `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

This pulls in `hibernate-validator`, the reference implementation of the Bean Validation specification. After adding this dependency, all `javax.validation` (or `jakarta.validation` in Jakarta EE 10+) annotations become active.

> **Note on namespaces:** Spring Boot 3.x uses Jakarta EE 10, so validation annotations are in the `jakarta.validation` package. Spring Boot 2.x uses `javax.validation`. All code in this lecture targets Spring Boot 3.x.

### 4.2 Bean Validation Annotations Reference

The following annotations are used in DevConnect. Each one is processed by Hibernate Validator at runtime when Spring triggers validation.

| Annotation | Package | What It Validates | Key Attributes |
|---|---|---|---|
| `@NotNull` | `jakarta.validation.constraints` | Field is not `null` | `message` |
| `@NotBlank` | `jakarta.validation.constraints` | String is not null and not empty after trimming whitespace | `message` |
| `@NotEmpty` | `jakarta.validation.constraints` | String/collection is not null and not empty (whitespace-only strings pass) | `message` |
| `@Email` | `jakarta.validation.constraints` | String matches email format | `message`, `regexp` |
| `@Size` | `jakarta.validation.constraints` | String/collection length is within bounds | `min`, `max`, `message` |
| `@Min` | `jakarta.validation.constraints` | Number is >= the specified minimum | `value`, `message` |
| `@Max` | `jakarta.validation.constraints` | Number is <= the specified maximum | `value`, `message` |
| `@Positive` | `jakarta.validation.constraints` | Number is strictly positive (> 0) | `message` |
| `@PositiveOrZero` | `jakarta.validation.constraints` | Number is zero or positive (>= 0) | `message` |
| `@Pattern` | `jakarta.validation.constraints` | String matches a regular expression | `regexp`, `message` |
| `@Past` | `jakarta.validation.constraints` | Date/time is in the past | `message` |
| `@Future` | `jakarta.validation.constraints` | Date/time is in the future | `message` |

### 4.3 Constraint Composition

Multiple validation annotations can be stacked on the same field. They are all evaluated independently, and all failures are collected:

```java
@NotBlank(message = "Name must not be blank")
@Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
private String name;
```

If the client sends an empty string for `name`, **both** constraints fail. Spring collects both failure messages and includes them in the `MethodArgumentNotValidException`. This is important: validation is exhaustive by default, not fail-fast.

---

## Section 5: Developer DTOs — Complete Implementation

### 5.1 Project Package Structure

After this lecture, the `dto` package looks like this:

```
com.devconnect
├── controller
│   ├── DeveloperController.java
│   └── ProjectController.java
├── dto
│   ├── developer
│   │   ├── CreateDeveloperRequest.java
│   │   ├── UpdateDeveloperRequest.java
│   │   └── DeveloperResponse.java
│   └── project
│       ├── CreateProjectRequest.java
│       └── ProjectResponse.java
├── entity
│   ├── Developer.java
│   ├── Project.java
│   ├── Skill.java
│   └── ProjectMember.java
├── repository
│   ├── DeveloperRepository.java
│   └── ProjectRepository.java
└── service
    ├── DeveloperService.java
    └── ProjectService.java
```

### 5.2 CreateDeveloperRequest

This DTO captures the data a client must provide when registering a new developer profile. Every field has validation constraints that reflect real business rules for DevConnect.

```java
package com.devconnect.dto.developer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating a new Developer profile on DevConnect.
 *
 * This object is the authoritative contract for what data a client must supply
 * when calling POST /api/developers. It carries Bean Validation annotations so
 * that invalid data is rejected by Spring before it reaches the service layer.
 *
 * Do NOT add JPA annotations here. This is a plain Java object.
 */
public class CreateDeveloperRequest {

    @NotBlank(message = "Name is required and must not be blank")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Email is required and must not be blank")
    @Email(message = "Email must be a valid email address")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;

    @Size(max = 2000, message = "Bio must not exceed 2000 characters")
    private String bio;  // Optional field — no @NotBlank

    @NotNull(message = "Years of experience is required")
    @Min(value = 0, message = "Years of experience cannot be negative")
    @Max(value = 60, message = "Years of experience cannot exceed 60")
    private Integer yearsOfExperience;

    /**
     * GitHub username must start with a letter or digit and may contain hyphens,
     * but cannot start or end with a hyphen. Maximum 39 characters per GitHub rules.
     * This field is optional.
     */
    @Pattern(
        regexp = "^[a-zA-Z0-9]([a-zA-Z0-9-]{0,37}[a-zA-Z0-9])?$",
        message = "GitHub username must be 1–39 characters and may only contain " +
                  "alphanumeric characters or single hyphens, and cannot begin or end with a hyphen"
    )
    private String githubUsername;

    @Size(max = 255, message = "LinkedIn URL must not exceed 255 characters")
    private String linkedinUrl;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public CreateDeveloperRequest() {
        // Default constructor required by Jackson for JSON deserialization
    }

    public CreateDeveloperRequest(
            String name,
            String email,
            String bio,
            Integer yearsOfExperience,
            String githubUsername,
            String linkedinUrl) {
        this.name = name;
        this.email = email;
        this.bio = bio;
        this.yearsOfExperience = yearsOfExperience;
        this.githubUsername = githubUsername;
        this.linkedinUrl = linkedinUrl;
    }

    // -------------------------------------------------------------------------
    // Getters and Setters
    // -------------------------------------------------------------------------

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Integer yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public String getGithubUsername() {
        return githubUsername;
    }

    public void setGithubUsername(String githubUsername) {
        this.githubUsername = githubUsername;
    }

    public String getLinkedinUrl() {
        return linkedinUrl;
    }

    public void setLinkedinUrl(String linkedinUrl) {
        this.linkedinUrl = linkedinUrl;
    }
}
```

**Key design decisions to note:**

- `bio` and `githubUsername` and `linkedinUrl` have no `@NotBlank` because they are optional fields. A developer may not have a bio or a GitHub profile.
- `yearsOfExperience` uses `@NotNull` with `Integer` (boxed type) rather than `int` (primitive). If you used a primitive `int`, a missing field in the JSON would deserialize to `0`, silently hiding the absence of data. Using `Integer` allows the field to be explicitly `null` when absent, which `@NotNull` then catches with a proper error message.
- The `@Pattern` on `githubUsername` is a real-world regular expression based on GitHub's username rules. Including realistic constraints teaches the habit of translating business rules into validation code.

### 5.3 UpdateDeveloperRequest

The update DTO is different from the create DTO in a subtle but important way: every field is optional here, because a PATCH or PUT operation may only update a subset of fields. Validation annotations still apply, but `@NotBlank` and `@NotNull` are removed from fields that were required only at creation time.

```java
package com.devconnect.dto.developer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for updating an existing Developer profile on DevConnect.
 *
 * All fields are optional. A null value for any field means "do not update
 * this field". The service layer is responsible for applying only the
 * non-null fields to the entity.
 *
 * Validation annotations still apply: if a client sends a non-null value
 * for a field, that value must still satisfy all constraints.
 */
public class UpdateDeveloperRequest {

    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @Email(message = "Email must be a valid email address")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;

    @Size(max = 2000, message = "Bio must not exceed 2000 characters")
    private String bio;

    @Min(value = 0, message = "Years of experience cannot be negative")
    @Max(value = 60, message = "Years of experience cannot exceed 60")
    private Integer yearsOfExperience;

    @Pattern(
        regexp = "^[a-zA-Z0-9]([a-zA-Z0-9-]{0,37}[a-zA-Z0-9])?$",
        message = "GitHub username must be 1–39 characters and may only contain " +
                  "alphanumeric characters or single hyphens, and cannot begin or end with a hyphen"
    )
    private String githubUsername;

    @Size(max = 255, message = "LinkedIn URL must not exceed 255 characters")
    private String linkedinUrl;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public UpdateDeveloperRequest() {
    }

    // -------------------------------------------------------------------------
    // Getters and Setters
    // -------------------------------------------------------------------------

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Integer yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public String getGithubUsername() {
        return githubUsername;
    }

    public void setGithubUsername(String githubUsername) {
        this.githubUsername = githubUsername;
    }

    public String getLinkedinUrl() {
        return linkedinUrl;
    }

    public void setLinkedinUrl(String linkedinUrl) {
        this.linkedinUrl = linkedinUrl;
    }
}
```

> **Important nuance:** Notice that `@Min` and `@Max` on `yearsOfExperience` still apply even though `yearsOfExperience` may be null. Bean Validation's numeric constraints (`@Min`, `@Max`, `@Positive`, etc.) skip validation when the value is `null` — they are only evaluated on non-null values. This is by specification and is the behavior you want: if a client omits the field, it is null and passes. If a client sends `-5`, it fails with `@Min`. If you needed to enforce that the field is always present, you would add `@NotNull`.

### 5.4 DeveloperResponse

The response DTO defines exactly what DevConnect returns to clients. It explicitly excludes sensitive or internal fields and flattens the `skills` relationship to a list of skill names, which is all the frontend needs for the developer card view.

```java
package com.devconnect.dto.developer;

import com.devconnect.entity.Developer;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response DTO for Developer data returned by DevConnect APIs.
 *
 * This class defines the stable public API contract for a Developer resource.
 * It deliberately excludes internal fields (version, passwordHash, etc.) and
 * flattens relationships for client convenience.
 *
 * The static factory method {@link #from(Developer)} is the single, canonical
 * way to produce a DeveloperResponse from a Developer entity. Centralizing the
 * mapping here means that if the entity or the response shape changes, there is
 * exactly one place to update.
 */
public class DeveloperResponse {

    private Long id;
    private String name;
    private String email;
    private String bio;
    private Integer yearsOfExperience;
    private String githubUsername;
    private String linkedinUrl;
    private List<String> skills;    // Flattened from Set<Skill> — client gets names only
    private int activeProjectCount; // Computed field — not a column in the developer table
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // -------------------------------------------------------------------------
    // Static Factory Method
    // -------------------------------------------------------------------------

    /**
     * Creates a {@link DeveloperResponse} from a {@link Developer} entity.
     *
     * This is a static factory method, not a mapper class. For the scale of
     * DevConnect, in-class mapping is clear and maintainable. If the project
     * grows to need more complex mapping, a dedicated mapper (MapStruct) is
     * the recommended next step.
     *
     * @param developer the Developer entity loaded from the repository; must not be null
     * @return a fully populated DeveloperResponse
     */
    public static DeveloperResponse from(Developer developer) {
        DeveloperResponse response = new DeveloperResponse();
        response.id = developer.getId();
        response.name = developer.getName();
        response.email = developer.getEmail();
        response.bio = developer.getBio();
        response.yearsOfExperience = developer.getYearsOfExperience();
        response.githubUsername = developer.getGithubUsername();
        response.linkedinUrl = developer.getLinkedinUrl();

        // Map the Set<Skill> to a List<String> of skill names
        // The null check guards against lazy-loading scenarios where skills
        // might not have been fetched from the database yet.
        if (developer.getSkills() != null) {
            response.skills = developer.getSkills()
                    .stream()
                    .map(skill -> skill.getName())
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            response.skills = List.of();
        }

        // Compute the number of active project memberships.
        // ProjectMember has a status field; we count only ACTIVE memberships.
        if (developer.getProjectMembers() != null) {
            response.activeProjectCount = (int) developer.getProjectMembers()
                    .stream()
                    .filter(pm -> "ACTIVE".equals(pm.getStatus()))
                    .count();
        } else {
            response.activeProjectCount = 0;
        }

        response.createdAt = developer.getCreatedAt();
        response.updatedAt = developer.getUpdatedAt();

        return response;
    }

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public DeveloperResponse() {
    }

    // -------------------------------------------------------------------------
    // Getters (no setters — this is a read-only response object)
    // -------------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getBio() {
        return bio;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public String getGithubUsername() {
        return githubUsername;
    }

    public String getLinkedinUrl() {
        return linkedinUrl;
    }

    public List<String> getSkills() {
        return skills;
    }

    public int getActiveProjectCount() {
        return activeProjectCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
```

**Key design decisions to note:**

- Response DTOs often do not have setters. The object is created once, by the `from()` factory method, and then serialized. Making it effectively immutable prevents accidental mutation in service or controller code.
- The `skills` field is a `List<String>` of skill names, not a `List<Skill>` or `Set<Skill>`. The client does not need the skill IDs or any other skill metadata on the developer card. Exposing only what the client needs is called **response shaping** and it reduces payload size and avoids over-fetching.
- `activeProjectCount` is a computed field that does not exist as a column on the `developer` table. This is only possible with a response DTO — you cannot add computed fields to a JPA entity without compromising the entity model.

---

## Section 6: Updating the Developer Service Layer

The service layer must now accept request DTOs as input and return response DTOs as output. It must no longer accept or return raw `Developer` entities at its public API boundary.

```java
package com.devconnect.service;

import com.devconnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.dto.developer.DeveloperResponse;
import com.devconnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.entity.Developer;
import com.devconnect.repository.DeveloperRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DeveloperService {

    private final DeveloperRepository developerRepository;

    public DeveloperService(DeveloperRepository developerRepository) {
        this.developerRepository = developerRepository;
    }

    // -------------------------------------------------------------------------
    // Create
    // -------------------------------------------------------------------------

    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        // Check for duplicate email before inserting
        if (developerRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException(
                "A developer with email '" + request.getEmail() + "' already exists"
            );
            // Note: In Lecture 7, we replace this generic RuntimeException
            // with a DuplicateResourceException that maps to 409 Conflict.
        }

        Developer developer = new Developer();
        developer.setName(request.getName());
        developer.setEmail(request.getEmail());
        developer.setBio(request.getBio());
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGithubUsername(request.getGithubUsername());
        developer.setLinkedinUrl(request.getLinkedinUrl());

        Developer saved = developerRepository.save(developer);
        return DeveloperResponse.from(saved);
    }

    // -------------------------------------------------------------------------
    // Read
    // -------------------------------------------------------------------------

    public List<DeveloperResponse> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponse::from)
                .collect(Collectors.toList());
    }

    public DeveloperResponse getDeveloperById(Long id) {
        Developer developer = developerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Developer not found with id: " + id));
                // Note: In Lecture 7, this becomes ResourceNotFoundException.
        return DeveloperResponse.from(developer);
    }

    // -------------------------------------------------------------------------
    // Update
    // -------------------------------------------------------------------------

    @Transactional
    public DeveloperResponse updateDeveloper(Long id, UpdateDeveloperRequest request) {
        Developer developer = developerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Developer not found with id: " + id));

        // Apply only the non-null fields from the request.
        // This implements a partial update (PATCH semantics) even through a PUT endpoint.
        if (request.getName() != null) {
            developer.setName(request.getName());
        }
        if (request.getEmail() != null) {
            // If a new email is supplied, check for duplicates against other developers
            if (!request.getEmail().equals(developer.getEmail())
                    && developerRepository.existsByEmail(request.getEmail())) {
                throw new RuntimeException(
                    "A developer with email '" + request.getEmail() + "' already exists"
                );
            }
            developer.setEmail(request.getEmail());
        }
        if (request.getBio() != null) {
            developer.setBio(request.getBio());
        }
        if (request.getYearsOfExperience() != null) {
            developer.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getGithubUsername() != null) {
            developer.setGithubUsername(request.getGithubUsername());
        }
        if (request.getLinkedinUrl() != null) {
            developer.setLinkedinUrl(request.getLinkedinUrl());
        }

        // No explicit save() call needed: the entity is managed by JPA within
        // the @Transactional boundary. Hibernate detects the dirty state and
        // issues an UPDATE when the transaction commits.
        return DeveloperResponse.from(developer);
    }

    // -------------------------------------------------------------------------
    // Delete
    // -------------------------------------------------------------------------

    @Transactional
    public void deleteDeveloper(Long id) {
        if (!developerRepository.existsById(id)) {
            throw new RuntimeException("Developer not found with id: " + id);
        }
        developerRepository.deleteById(id);
    }
}
```

---

## Section 7: Updating the Developer Controller with @Valid

The controller is where `@Valid` is applied. This single annotation is the trigger that tells Spring to run the Bean Validation constraints on the incoming request body before the method body executes.

```java
package com.devconnect.controller;

import com.devconnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.dto.developer.DeveloperResponse;
import com.devconnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.service.DeveloperService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for Developer resources in DevConnect.
 *
 * This controller is intentionally thin: it handles HTTP concerns only
 * (request parsing, response wrapping, status codes). All business logic
 * lives in {@link DeveloperService}.
 */
@RestController
@RequestMapping("/api/developers")
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    /**
     * POST /api/developers
     *
     * Creates a new developer profile. The request body is validated by
     * Bean Validation before the method body executes. If any constraint
     * is violated, Spring throws MethodArgumentNotValidException and returns
     * a 400 Bad Request before this method is called.
     */
    @PostMapping
    public ResponseEntity<DeveloperResponse> createDeveloper(
            @Valid @RequestBody CreateDeveloperRequest request) {

        DeveloperResponse response = developerService.createDeveloper(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/developers
     *
     * Returns all developer profiles. No request body, no validation needed.
     */
    @GetMapping
    public ResponseEntity<List<DeveloperResponse>> getAllDevelopers() {
        return ResponseEntity.ok(developerService.getAllDevelopers());
    }

    /**
     * GET /api/developers/{id}
     *
     * Returns a single developer by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<DeveloperResponse> getDeveloperById(@PathVariable Long id) {
        return ResponseEntity.ok(developerService.getDeveloperById(id));
    }

    /**
     * PUT /api/developers/{id}
     *
     * Updates a developer's profile. Fields not included in the request body
     * (i.e., those that are null) are left unchanged in the database.
     */
    @PutMapping("/{id}")
    public ResponseEntity<DeveloperResponse> updateDeveloper(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDeveloperRequest request) {

        DeveloperResponse response = developerService.updateDeveloper(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * DELETE /api/developers/{id}
     *
     * Deletes a developer profile.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDeveloper(@PathVariable Long id) {
        developerService.deleteDeveloper(id);
        return ResponseEntity.noContent().build();
    }
}
```

### 7.1 What @Valid Does — And What Happens Without It

`@Valid` is from `jakarta.validation` and tells Spring's argument resolution infrastructure to run the Bean Validation engine on the annotated parameter before passing it to the method.

**The exact sequence of events when `@Valid` is present:**

1. Spring's `RequestResponseBodyMethodProcessor` deserializes the JSON body into a `CreateDeveloperRequest` object (Jackson does this).
2. Spring then calls the Bean Validation engine (Hibernate Validator) on the deserialized object.
3. Hibernate Validator evaluates every constraint annotation on every field.
4. If any constraint fails, Spring throws `MethodArgumentNotValidException` immediately. The controller method body is never entered.
5. If all constraints pass, the controller method is called with the validated object.

**What happens without `@Valid`:**

```java
// WRONG — no @Valid
@PostMapping
public ResponseEntity<DeveloperResponse> createDeveloper(
        @RequestBody CreateDeveloperRequest request) {
    // The request object is here, but NONE of the constraints were evaluated.
    // An empty name, a bad email, a 50,000-character bio — all pass through.
    DeveloperResponse response = developerService.createDeveloper(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
}
```

Without `@Valid`, the constraint annotations on your DTO are decorative. They have no runtime effect. This is one of the most common mistakes in Spring Boot API development: developers add `@NotBlank` and `@Email` to their DTOs but forget `@Valid` on the controller parameter, and the validation silently does nothing.

### 7.2 @Validated vs @Valid

Spring also provides `@Validated` (from `org.springframework.validation.annotation`). The difference:

- `@Valid` is the standard Jakarta EE annotation. Use it on method parameters in controllers when you want standard Bean Validation.
- `@Validated` is Spring's extension. It supports **validation groups** — a feature that lets you run different subsets of constraints depending on context (e.g., different rules for `create` vs `update`). It can also be placed at the class level to enable method-level validation on `@Service` beans.

For the current stage of DevConnect, `@Valid` is the correct choice.

---

## Section 8: What MethodArgumentNotValidException Is

When `@Valid` triggers constraint violations, Spring's `HandlerMethodArgumentResolver` wraps all the violation details into a `MethodArgumentNotValidException`. This is a subclass of `BindException` from `org.springframework.web.bind`.

**What it contains:**

- A `BindingResult` with a list of `FieldError` objects. Each `FieldError` tells you:
  - Which field failed (`"name"`, `"email"`, etc.)
  - What the rejected value was (`""`, `"not-an-email"`, etc.)
  - What the constraint message was (`"Name is required and must not be blank"`)

**What Spring does with it by default (before Lecture 7):**

Spring's default error handling for `MethodArgumentNotValidException` returns an HTTP `400 Bad Request`. The response body, however, is Spring's internal error structure — a JSON object with fields like `timestamp`, `status`, `error`, `path`, and a `errors` array. This structure is stable but opaque: the frontend team must parse Spring's specific format.

In Lecture 7, you will write a `@RestControllerAdvice` that intercepts `MethodArgumentNotValidException` and transforms it into DevConnect's own standardized error response format, which the frontend team has agreed upon.

For now, know that:
- `MethodArgumentNotValidException` is thrown automatically by Spring when `@Valid` finds violations.
- It produces a `400 Bad Request` response by default.
- You do not need to catch it in the controller — Spring's exception resolver handles it.

---

## Section 9: Project DTOs — Complete Implementation

### 9.1 CreateProjectRequest

```java
package com.devconnect.dto.project;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Request DTO for creating a new collaboration project on DevConnect.
 *
 * Called by POST /api/projects.
 */
public class CreateProjectRequest {

    @NotBlank(message = "Project title is required and must not be blank")
    @Size(min = 3, max = 200, message = "Project title must be between 3 and 200 characters")
    private String title;

    @NotBlank(message = "Project description is required and must not be blank")
    @Size(min = 20, max = 5000, message = "Description must be between 20 and 5000 characters")
    private String description;

    @NotNull(message = "Owner developer ID is required")
    @Positive(message = "Owner developer ID must be a positive number")
    private Long ownerDeveloperId;

    /**
     * Maximum number of developers the project owner wants to collaborate with.
     * Optional — if not specified, the project has no stated team size limit.
     */
    @Positive(message = "Max team size must be a positive number")
    private Integer maxTeamSize;

    /**
     * Expected project deadline. Must be a future date if provided.
     */
    @Future(message = "Project deadline must be a future date")
    private LocalDate deadline;

    /**
     * Repository URL for the project. Optional.
     */
    @Size(max = 500, message = "Repository URL must not exceed 500 characters")
    private String repositoryUrl;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public CreateProjectRequest() {
    }

    public CreateProjectRequest(
            String title,
            String description,
            Long ownerDeveloperId,
            Integer maxTeamSize,
            LocalDate deadline,
            String repositoryUrl) {
        this.title = title;
        this.description = description;
        this.ownerDeveloperId = ownerDeveloperId;
        this.maxTeamSize = maxTeamSize;
        this.deadline = deadline;
        this.repositoryUrl = repositoryUrl;
    }

    // -------------------------------------------------------------------------
    // Getters and Setters
    // -------------------------------------------------------------------------

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getOwnerDeveloperId() {
        return ownerDeveloperId;
    }

    public void setOwnerDeveloperId(Long ownerDeveloperId) {
        this.ownerDeveloperId = ownerDeveloperId;
    }

    public Integer getMaxTeamSize() {
        return maxTeamSize;
    }

    public void setMaxTeamSize(Integer maxTeamSize) {
        this.maxTeamSize = maxTeamSize;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public void setRepositoryUrl(String repositoryUrl) {
        this.repositoryUrl = repositoryUrl;
    }
}
```

### 9.2 ProjectResponse

```java
package com.devconnect.dto.project;

import com.devconnect.entity.Project;
import com.devconnect.entity.ProjectMember;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response DTO for Project data returned by DevConnect APIs.
 *
 * Includes a summary of team members as nested {@link MemberSummary} objects,
 * which gives the frontend enough information to render a project card without
 * needing to call a separate /api/developers endpoint for each member.
 */
public class ProjectResponse {

    private Long id;
    private String title;
    private String description;
    private Long ownerDeveloperId;
    private String ownerName;   // Denormalized for convenience — avoids a second API call
    private Integer maxTeamSize;
    private int currentMemberCount;
    private LocalDate deadline;
    private String repositoryUrl;
    private String status;      // OPEN, IN_PROGRESS, COMPLETED, CANCELLED
    private List<MemberSummary> members;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // -------------------------------------------------------------------------
    // Nested DTO for member summaries
    // -------------------------------------------------------------------------

    /**
     * A lightweight summary of a project member.
     *
     * This is a static nested class (not a separate file) because it only makes
     * sense in the context of a ProjectResponse. If it were reused elsewhere,
     * it would be promoted to a top-level class.
     */
    public static class MemberSummary {
        private Long developerId;
        private String developerName;
        private String role;         // OWNER, COLLABORATOR, APPLICANT
        private String status;       // ACTIVE, INVITED, PENDING, LEFT

        public MemberSummary() {
        }

        public static MemberSummary from(ProjectMember pm) {
            MemberSummary summary = new MemberSummary();
            summary.developerId = pm.getDeveloper().getId();
            summary.developerName = pm.getDeveloper().getName();
            summary.role = pm.getRole();
            summary.status = pm.getStatus();
            return summary;
        }

        public Long getDeveloperId() { return developerId; }
        public String getDeveloperName() { return developerName; }
        public String getRole() { return role; }
        public String getStatus() { return status; }
    }

    // -------------------------------------------------------------------------
    // Static Factory Method
    // -------------------------------------------------------------------------

    public static ProjectResponse from(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.id = project.getId();
        response.title = project.getTitle();
        response.description = project.getDescription();
        response.ownerDeveloperId = project.getOwner().getId();
        response.ownerName = project.getOwner().getName();
        response.maxTeamSize = project.getMaxTeamSize();
        response.deadline = project.getDeadline();
        response.repositoryUrl = project.getRepositoryUrl();
        response.status = project.getStatus();

        if (project.getMembers() != null) {
            response.members = project.getMembers()
                    .stream()
                    .map(MemberSummary::from)
                    .collect(Collectors.toList());

            // Count only members with ACTIVE status for currentMemberCount
            response.currentMemberCount = (int) project.getMembers()
                    .stream()
                    .filter(pm -> "ACTIVE".equals(pm.getStatus()))
                    .count();
        } else {
            response.members = List.of();
            response.currentMemberCount = 0;
        }

        response.createdAt = project.getCreatedAt();
        response.updatedAt = project.getUpdatedAt();

        return response;
    }

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public ProjectResponse() {
    }

    // -------------------------------------------------------------------------
    // Getters
    // -------------------------------------------------------------------------

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Long getOwnerDeveloperId() { return ownerDeveloperId; }
    public String getOwnerName() { return ownerName; }
    public Integer getMaxTeamSize() { return maxTeamSize; }
    public int getCurrentMemberCount() { return currentMemberCount; }
    public LocalDate getDeadline() { return deadline; }
    public String getRepositoryUrl() { return repositoryUrl; }
    public String getStatus() { return status; }
    public List<MemberSummary> getMembers() { return members; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
```

### 9.3 Updating ProjectService and ProjectController

The project service and controller follow the same pattern as the developer layer. The key lines that differ:

**ProjectService:**

```java
package com.devconnect.service;

import com.devconnect.dto.project.CreateProjectRequest;
import com.devconnect.dto.project.ProjectResponse;
import com.devconnect.entity.Developer;
import com.devconnect.entity.Project;
import com.devconnect.entity.ProjectMember;
import com.devconnect.repository.DeveloperRepository;
import com.devconnect.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectService(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        Developer owner = developerRepository.findById(request.getOwnerDeveloperId())
                .orElseThrow(() -> new RuntimeException(
                    "Developer not found with id: " + request.getOwnerDeveloperId()
                ));

        Project project = new Project();
        project.setTitle(request.getTitle());
        project.setDescription(request.getDescription());
        project.setOwner(owner);
        project.setMaxTeamSize(request.getMaxTeamSize());
        project.setDeadline(request.getDeadline());
        project.setRepositoryUrl(request.getRepositoryUrl());
        project.setStatus("OPEN");

        // Automatically add the owner as an ACTIVE OWNER member
        ProjectMember ownerMembership = new ProjectMember();
        ownerMembership.setProject(project);
        ownerMembership.setDeveloper(owner);
        ownerMembership.setRole("OWNER");
        ownerMembership.setStatus("ACTIVE");
        project.getMembers().add(ownerMembership);

        Project saved = projectRepository.save(project);
        return ProjectResponse.from(saved);
    }

    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponse::from)
                .collect(Collectors.toList());
    }

    public ProjectResponse getProjectById(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found with id: " + id));
        return ProjectResponse.from(project);
    }

    @Transactional
    public void deleteProject(Long id) {
        if (!projectRepository.existsById(id)) {
            throw new RuntimeException("Project not found with id: " + id);
        }
        projectRepository.deleteById(id);
    }
}
```

**ProjectController:**

```java
package com.devconnect.controller;

import com.devconnect.dto.project.CreateProjectRequest;
import com.devconnect.dto.project.ProjectResponse;
import com.devconnect.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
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
    public ResponseEntity<ProjectResponse> getProjectById(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.getProjectById(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.noContent().build();
    }
}
```

---

## Section 10: Common Mistakes

### Mistake 1 — Forgetting @Valid on the Controller Parameter

**Wrong:**
```java
@PostMapping
public ResponseEntity<DeveloperResponse> createDeveloper(
        @RequestBody CreateDeveloperRequest request) {   // No @Valid!
    // All the @NotBlank, @Email, @Size annotations on CreateDeveloperRequest
    // are completely ignored. Bad data reaches the service and the database.
    return ResponseEntity.status(HttpStatus.CREATED)
            .body(developerService.createDeveloper(request));
}
```

**Correct:**
```java
@PostMapping
public ResponseEntity<DeveloperResponse> createDeveloper(
        @Valid @RequestBody CreateDeveloperRequest request) {   // @Valid is here
    return ResponseEntity.status(HttpStatus.CREATED)
            .body(developerService.createDeveloper(request));
}
```

**Rule:** Every controller method that accepts a `@RequestBody` must have `@Valid` immediately before it for Bean Validation to run.

---

### Mistake 2 — Using a Primitive Instead of a Boxed Type for Optional Numeric Fields

**Wrong:**
```java
// In CreateDeveloperRequest:
@NotNull(message = "Years of experience is required")
@Min(value = 0, message = "Years of experience cannot be negative")
private int yearsOfExperience;  // primitive int
```

When a client sends a JSON body that omits `yearsOfExperience`, Jackson deserializes the missing field as `0` (the default for `int`). The `@NotNull` constraint is never triggered because primitives can never be null. A required field goes silently undetected.

**Correct:**
```java
@NotNull(message = "Years of experience is required")
@Min(value = 0, message = "Years of experience cannot be negative")
private Integer yearsOfExperience;  // boxed Integer
```

With `Integer`, a missing field deserializes to `null`, and `@NotNull` correctly fires.

---

### Mistake 3 — Returning JPA Entities from the Controller

**Wrong:**
```java
// In DeveloperController — DO NOT DO THIS:
@GetMapping("/{id}")
public ResponseEntity<Developer> getDeveloperById(@PathVariable Long id) {
    Developer developer = developerRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Not found"));
    return ResponseEntity.ok(developer);   // Returns the raw entity
}
```

This exposes all internal fields, risks infinite recursion on bidirectional relationships, and couples the HTTP contract to the database schema.

**Correct:**
```java
@GetMapping("/{id}")
public ResponseEntity<DeveloperResponse> getDeveloperById(@PathVariable Long id) {
    return ResponseEntity.ok(developerService.getDeveloperById(id));
    // getDeveloperById returns DeveloperResponse, not Developer
}
```

---

### Mistake 4 — Reusing One DTO for Both Create and Update

**Wrong:**
```java
// One DTO for everything:
public class DeveloperDto {
    @NotBlank  // Required for create, but not for update
    private String name;
    @Email
    private String email;
    // ...
}

// Then in the controller:
@PostMapping
public ResponseEntity<DeveloperResponse> create(@Valid @RequestBody DeveloperDto dto) { ... }

@PutMapping("/{id}")
public ResponseEntity<DeveloperResponse> update(@PathVariable Long id,
                                                 @Valid @RequestBody DeveloperDto dto) { ... }
```

When used for update, `@NotBlank` on `name` means the client cannot do a partial update that omits the name — even if they only want to update the bio.

**Correct:** Maintain separate `CreateDeveloperRequest` and `UpdateDeveloperRequest` classes. They will diverge over time as requirements change, and keeping them separate avoids convoluted validation logic.

---

### Mistake 5 — Performing Mapping in the Controller

**Wrong:**
```java
@PostMapping
public ResponseEntity<DeveloperResponse> createDeveloper(
        @Valid @RequestBody CreateDeveloperRequest request) {

    // Don't map here — the controller is not the right place for this logic
    Developer developer = new Developer();
    developer.setName(request.getName());
    developer.setEmail(request.getEmail());
    // ...
    Developer saved = developerRepository.save(developer);

    DeveloperResponse response = new DeveloperResponse();
    response.setId(saved.getId());
    // ...
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
}
```

Controllers become bloated and untestable when they contain mapping and persistence logic.

**Correct:** Mapping belongs in the service layer (or in a dedicated mapper). Controllers call service methods and return the result.

---

### Mistake 6 — Putting @Valid on Path Variables or Request Params Without Class-Level @Validated

**Wrong:**
```java
@GetMapping("/{id}")
public ResponseEntity<DeveloperResponse> getDeveloperById(
        @Valid @Positive @PathVariable Long id) {  // @Valid doesn't work here
    return ResponseEntity.ok(developerService.getDeveloperById(id));
}
```

`@Valid` only works on method parameters that are objects. For path variables and request parameters, you need `@Validated` at the class level and the constraint annotations work natively.

**Correct:**
```java
@Validated   // <-- at the class level on the controller
@RestController
@RequestMapping("/api/developers")
public class DeveloperController {

    @GetMapping("/{id}")
    public ResponseEntity<DeveloperResponse> getDeveloperById(
            @Positive(message = "Developer ID must be positive") @PathVariable Long id) {
        return ResponseEntity.ok(developerService.getDeveloperById(id));
    }
}
```

---

## Section 11: Assignment — Feature Tickets

Complete the following tickets as your hands-on assignment for this lecture. Each ticket references the DevConnect backlog and should result in working, compilable code.

---

**Ticket DC-61: Add SkillRequest and SkillResponse DTOs**

The `Skill` entity currently has `id`, `name`, `category`, and `description`. Create:
- `CreateSkillRequest` with `@NotBlank name`, `@NotBlank category`, and optional `@Size(max=500) description`.
- `SkillResponse` with all four fields and a static `from(Skill skill)` factory method.
- Update `SkillService` and `SkillController` to use these DTOs.

---

**Ticket DC-62: Add Validation to CreateProjectRequest — Required Skills**

A project should declare what skills it requires. Add a field:
```java
private List<@NotNull @Positive Long> requiredSkillIds;
```

This is a list of skill IDs. The outer `@NotNull` ensures the list itself is provided (it can be empty, just not absent). Each element must be a positive number. The `@NotNull` and `@Positive` annotations inside the list's generic parameter are called **container element constraints** and require `spring-boot-starter-validation` 3.x.

---

**Ticket DC-63: Implement ProjectApplicationRequest DTO**

Create `ProjectApplicationRequest` for when a developer applies to join a project via `POST /api/projects/{projectId}/apply`:
- `@NotNull @Positive Long applicantDeveloperId`
- `@NotBlank @Size(max=1000) String applicationMessage`

Add the corresponding controller endpoint and a stub service method (throw `UnsupportedOperationException` for now — the business logic will be added in a later lecture).

---

**Ticket DC-64: Add Custom Constraint — NoHtmlContent**

Bios and project descriptions should not contain raw HTML (to prevent XSS injection in the frontend). Create a custom Bean Validation constraint:

1. Define a `@NoHtmlContent` annotation with `@Constraint(validatedBy = NoHtmlContentValidator.class)`.
2. Implement `NoHtmlContentValidator implements ConstraintValidator<NoHtmlContent, String>` that rejects strings containing `<` or `>` characters.
3. Apply `@NoHtmlContent` to the `bio` field in `CreateDeveloperRequest` and the `description` field in `CreateProjectRequest`.

---

**Ticket DC-65: Add DeveloperSummaryResponse**

Some API responses only need minimal developer data — an ID and a name. Create `DeveloperSummaryResponse` with just `id` and `name`. Update `ProjectResponse.MemberSummary` to include a `DeveloperSummaryResponse ownerSummary` field instead of individual `ownerDeveloperId` and `ownerName` fields. This models a more structured API design where nested entities are consistent objects, not ad-hoc individual fields.

---

## Section 12: Definitions Summary Table

| Term | Definition |
|---|---|
| **DTO (Data Transfer Object)** | A plain Java object whose sole purpose is to carry data across a process boundary. Contains no JPA annotations or persistence logic. |
| **Request DTO** | A DTO that represents data sent by a client to the server (in a request body). Carries Bean Validation annotations to enforce input constraints. |
| **Response DTO** | A DTO that represents data sent by the server to a client. Shaped specifically for client consumption and decoupled from the internal entity model. |
| **Bean Validation** | A Java EE / Jakarta EE specification (JSR-380) that defines a standard way to declare constraints on object fields using annotations. Implemented by Hibernate Validator. |
| **@NotBlank** | Bean Validation annotation that rejects null values and strings that are empty or contain only whitespace. |
| **@NotNull** | Bean Validation annotation that rejects null values. Does not evaluate the content of the value. |
| **@NotEmpty** | Bean Validation annotation that rejects null values and empty strings or collections. Does not trim whitespace (whitespace-only strings pass). |
| **@Email** | Bean Validation annotation that validates that a string is a syntactically valid email address. |
| **@Size** | Bean Validation annotation that constrains the length of a string or the size of a collection within a `min` and `max` bound. |
| **@Min / @Max** | Bean Validation annotations that constrain numeric values to a minimum or maximum value. Null values are skipped. |
| **@Positive** | Bean Validation annotation that constrains a number to be strictly greater than zero. Null values are skipped. |
| **@Pattern** | Bean Validation annotation that validates a string against a regular expression. |
| **@Future** | Bean Validation annotation that validates that a date or time value is in the future. |
| **@Valid** | Jakarta EE annotation placed on a controller method parameter to trigger Bean Validation on the deserialized object before the method body executes. |
| **@Validated** | Spring annotation that extends `@Valid`. Supports validation groups and can be placed at the class level to enable method-level validation on Spring beans. |
| **MethodArgumentNotValidException** | Spring exception thrown when `@Valid` detects one or more constraint violations. Contains a `BindingResult` with all `FieldError` details. Produces a 400 Bad Request response. |
| **Static Factory Method** | A static method on a class that constructs and returns an instance of the class. Used in DTOs as `DeveloperResponse.from(developer)` to centralize entity-to-DTO mapping. |
| **Response Shaping** | The practice of designing response DTOs to contain only the data the client needs, rather than dumping all available data from the entity. Reduces payload size and avoids over-fetching. |
| **Tight Coupling** | A design condition where two components are so dependent on each other's implementation details that changes to one require changes to the other. Exposing JPA entities via REST creates tight coupling between the database schema and the HTTP API contract. |
| **Hibernate Validator** | The reference implementation of the Bean Validation specification. It is the library that actually evaluates constraint annotations at runtime. |
| **Container Element Constraints** | Bean Validation constraints applied to the element type of a generic container, e.g., `List<@NotNull Long>`. Supported from Bean Validation 2.0 / Jakarta Validation 3.0. |
