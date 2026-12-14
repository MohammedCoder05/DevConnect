# Lecture 2: Building REST APIs with Controllers and HTTP Design
### DevConnect | Module 1 — Spring Boot Foundations

---

## 🎯 Learning Objectives

By the end of this lecture, you will be able to:
1. Explain REST architectural constraints and why they matter
2. Map HTTP methods to CRUD operations correctly
3. Use `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping`, `@DeleteMapping`
4. Extract data from requests using `@PathVariable`, `@RequestParam`, `@RequestBody`
5. Return HTTP responses with correct status codes using `ResponseEntity`
6. Build a complete in-memory Developer Profile CRUD API for DevConnect

---

## 1. The Product Problem

DevConnect's server is running. But it can only return a hardcoded health string. Developers who want to use the platform cannot create profiles, fetch other developers' information, update their bios, or delete their accounts. Our backend has no way to receive or return real user data.

We need a **standardized communication protocol** between clients (web browsers, mobile apps, Postman) and our Spring Boot server. That protocol is REST.

---

## 2. REST Architecture

### Definition

**REST** (Representational State Transfer) is an architectural style for distributed systems, defined by Roy Fielding in his 2000 doctoral dissertation. It is not a protocol or a standard — it is a set of constraints that, when followed, produce scalable, maintainable APIs.

### The Core Constraints of REST

**1. Client-Server Separation**
The client and server are independent. The client does not care how the server stores data. The server does not care what the client's UI looks like. They communicate only through the API interface.

**2. Statelessness**
Each HTTP request must contain all information needed to process it. The server does not store session state between requests. If authentication is needed, every request carries the credentials (we will use JWT tokens in Lecture 10).

**3. Uniform Interface**
The API exposes a consistent interface based on resources and standard HTTP methods. This is the most important constraint for daily development.

**4. Resource Identification through URLs**
Everything is a **resource** — a developer profile, a project, a skill. Each resource has a unique URL (its **URI** — Uniform Resource Identifier).

### Resources and URLs

In REST, your data model maps to URL patterns called **resource endpoints**:

```
Resource: Developer Profile
Collection URL: /api/v1/developers          → all developers
Single item URL: /api/v1/developers/{id}   → one developer by ID

Resource: Project
Collection URL: /api/v1/projects
Single item URL: /api/v1/projects/{id}

Resource: Skill
Collection URL: /api/v1/skills
Single item URL: /api/v1/skills/{id}
```

**URL Design Rules:**
- Use **nouns**, never verbs: `/api/v1/developers` not `/api/v1/getDevelopers`
- Use **plural** for collections: `/developers` not `/developer`
- Use **lowercase** with hyphens: `/join-requests` not `/joinRequests`
- Use **hierarchical** paths for nested resources: `/projects/{id}/members`
- Version your API: `/api/v1/` prefix so you can release v2 later without breaking v1

---

## 3. HTTP Methods: The Verbs of REST

HTTP methods define the **operation** being performed on a resource. Think of URLs as nouns and HTTP methods as verbs.

| HTTP Method | CRUD Operation | Meaning | Idempotent? | Safe? |
|-------------|---------------|---------|------------|-------|
| `GET` | Read | Retrieve a resource or list | ✅ Yes | ✅ Yes |
| `POST` | Create | Create a new resource | ❌ No | ❌ No |
| `PUT` | Update (full) | Replace an entire resource | ✅ Yes | ❌ No |
| `PATCH` | Update (partial) | Update specific fields | ✅ Yes | ❌ No |
| `DELETE` | Delete | Remove a resource | ✅ Yes | ❌ No |

**Idempotent** means calling the same operation multiple times produces the same result as calling it once. `GET /developers/1` always returns the same developer. `PUT /developers/1` with the same body always results in the same state. `POST /developers` creates a new developer every time — not idempotent.

**Safe** means the operation does not modify server state. Only `GET` is safe.

### DevConnect API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/developers` | List all developer profiles |
| `GET` | `/api/v1/developers/{id}` | Get one developer by ID |
| `GET` | `/api/v1/developers/search?skill=Java` | Search by skill |
| `POST` | `/api/v1/developers` | Create a new developer profile |
| `PUT` | `/api/v1/developers/{id}` | Replace a developer profile |
| `PATCH` | `/api/v1/developers/{id}` | Update specific fields |
| `DELETE` | `/api/v1/developers/{id}` | Delete a developer profile |

---

## 4. The Developer Model

Before writing controllers, we need a Java class to represent a developer profile. Create this file:

**`src/main/java/com/devconnect/model/Developer.java`**

```java
package com.devconnect.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Developer represents a user's profile on DevConnect.
 * This is a plain Java class (POJO) for now.
 * In Lecture 4, we will add JPA annotations to persist it in a database.
 */
public class Developer {

    private Long id;
    private String name;
    private String email;
    private String bio;
    private List<String> skills;        // e.g., ["Java", "Spring Boot", "React"]
    private String githubUrl;
    private String linkedinUrl;
    private LocalDateTime createdAt;

    // ─── Constructors ────────────────────────────────────────────

    public Developer() {}

    public Developer(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.skills = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
    }

    // ─── Getters and Setters ─────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }

    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }

    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
```

---

## 5. Spring MVC Annotation Reference

### `@RestController`

**Definition:** Composite annotation marking a class as an HTTP controller. Equivalent to `@Controller + @ResponseBody`. All methods automatically serialize return values to JSON (via Jackson).

**Use case:** Every API controller in DevConnect.

### `@RequestMapping`

**Definition:** Maps HTTP requests to a class or method. When placed on a class, it sets the base URL for all methods in that class.

```java
@RequestMapping("/api/v1/developers")
// All methods in this class are under /api/v1/developers
```

### HTTP Method Annotations

```java
@GetMapping("/path")       // GET  — read data
@PostMapping("/path")      // POST — create data
@PutMapping("/path")       // PUT  — replace entire resource
@PatchMapping("/path")     // PATCH — update specific fields
@DeleteMapping("/path")    // DELETE — remove resource
```

These are all shortcuts for `@RequestMapping(method = RequestMethod.GET/POST/...)`.

### `@PathVariable`

**Definition:** Extracts a value from the URI path.

```java
// URL: GET /api/v1/developers/42
@GetMapping("/{id}")
public Developer getById(@PathVariable Long id) {
    // id = 42
}

// Multiple path variables
// URL: GET /api/v1/projects/5/members/10
@GetMapping("/projects/{projectId}/members/{memberId}")
public Member getMember(
    @PathVariable Long projectId,
    @PathVariable Long memberId) { ... }
```

**Use case:** When the value identifies a specific resource (ID, username, slug).

### `@RequestParam`

**Definition:** Extracts a value from the URL's query string (after `?`).

```java
// URL: GET /api/v1/developers/search?skill=Java&city=Bangalore
@GetMapping("/search")
public List<Developer> search(
    @RequestParam(required = false) String skill,
    @RequestParam(required = false) String city,
    @RequestParam(defaultValue = "0") int page,
    @RequestParam(defaultValue = "20") int size) { ... }
```

**Parameters:**
- `required = false` — parameter is optional (default is `true`)
- `defaultValue` — value used when parameter is absent

**Use case:** Filtering, sorting, pagination, and search.

### `@RequestBody`

**Definition:** Deserializes the HTTP request body (JSON) into a Java object using Jackson.

```java
// Client sends:
// POST /api/v1/developers
// Content-Type: application/json
// Body: {"name":"Riya","email":"riya@test.com","skills":["Java"]}

@PostMapping
public Developer create(@RequestBody Developer developer) {
    // developer.getName() = "Riya"
    // developer.getEmail() = "riya@test.com"
    // developer.getSkills() = ["Java"]
}
```

**Use case:** Create and update endpoints that receive structured data.

---

## 6. ResponseEntity: Full Control Over HTTP Responses

### What Is ResponseEntity?

**`ResponseEntity<T>`** is a Spring class that represents an entire HTTP response — status code, headers, and body — as a Java object. Using `ResponseEntity` gives you explicit control over what goes back to the client.

**Why not just return the object directly?**

```java
// WITHOUT ResponseEntity — Spring always returns 200 OK
@PostMapping
public Developer create(@RequestBody Developer developer) {
    return developerService.create(developer);
    // Problem: returns 200 OK for a creation — should be 201 Created
}

// WITH ResponseEntity — you control the status code
@PostMapping
public ResponseEntity<Developer> create(@RequestBody Developer developer) {
    Developer saved = developerService.create(developer);
    return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    // Returns 201 Created with the developer in the body
}
```

### ResponseEntity Builder Methods

```java
// 200 OK with body
ResponseEntity.ok(developer)
ResponseEntity.ok().body(developer)

// 201 Created with body
ResponseEntity.status(HttpStatus.CREATED).body(developer)

// 204 No Content (no body)
ResponseEntity.noContent().build()

// 404 Not Found (no body)
ResponseEntity.notFound().build()

// 400 Bad Request with body
ResponseEntity.badRequest().body(errorMessage)

// Custom status with body
ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse)
```

### HTTP Status Code Reference

| Code | Name | When to Use |
|------|------|-------------|
| 200 | OK | Successful GET, PUT, PATCH |
| 201 | Created | Successful POST (resource created) |
| 204 | No Content | Successful DELETE (no body to return) |
| 400 | Bad Request | Validation failed, malformed JSON |
| 401 | Unauthorized | Not authenticated |
| 403 | Forbidden | Authenticated but not authorized |
| 404 | Not Found | Resource does not exist |
| 409 | Conflict | Duplicate resource (e.g., email already exists) |
| 422 | Unprocessable Entity | Business rule violation |
| 500 | Internal Server Error | Unexpected server-side failure |

---

## 7. Building the Full Developer Profile API

Now we build the complete CRUD API. This uses in-memory storage — data is lost on restart. We will fix this permanently in Lecture 4.

**`src/main/java/com/devconnect/controller/DeveloperController.java`**

```java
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

    // ─── In-Memory Storage ────────────────────────────────────────
    // ConcurrentHashMap is thread-safe — safe for concurrent requests
    // AtomicLong is thread-safe for ID generation
    // WARNING: All data is lost when the server restarts!
    private final Map<Long, Developer> developerStore = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    // ─── GET All Developers ───────────────────────────────────────

    /**
     * GET /api/v1/developers
     * Returns all developer profiles.
     *
     * Response: 200 OK + JSON array of developers
     */
    @GetMapping
    public ResponseEntity<List<Developer>> getAllDevelopers() {
        List<Developer> developers = new ArrayList<>(developerStore.values());
        return ResponseEntity.ok(developers);
    }

    // ─── GET Developer by ID ──────────────────────────────────────

    /**
     * GET /api/v1/developers/{id}
     * Returns a single developer profile by their ID.
     *
     * @param id The developer's ID from the URL path
     * Response: 200 OK + developer, or 404 Not Found
     */
    @GetMapping("/{id}")
    public ResponseEntity<Developer> getDeveloperById(@PathVariable Long id) {
        Developer developer = developerStore.get(id);

        if (developer == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(developer);
    }

    // ─── POST Create Developer ────────────────────────────────────

    /**
     * POST /api/v1/developers
     * Creates a new developer profile.
     *
     * @param developer The developer data from the request body (JSON)
     * Response: 201 Created + the created developer with generated ID
     */
    @PostMapping
    public ResponseEntity<Developer> createDeveloper(@RequestBody Developer developer) {
        // Check for duplicate email
        boolean emailExists = developerStore.values().stream()
            .anyMatch(d -> d.getEmail() != null &&
                          d.getEmail().equalsIgnoreCase(developer.getEmail()));

        if (emailExists) {
            // 409 Conflict — duplicate resource
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        // Assign ID and timestamp
        long id = idCounter.getAndIncrement();
        developer.setId(id);
        developer.setCreatedAt(LocalDateTime.now());

        if (developer.getSkills() == null) {
            developer.setSkills(new ArrayList<>());
        }

        developerStore.put(id, developer);

        // 201 Created — resource was created successfully
        return ResponseEntity.status(HttpStatus.CREATED).body(developer);
    }

    // ─── PUT Update Developer (Full Replace) ─────────────────────

    /**
     * PUT /api/v1/developers/{id}
     * Replaces an entire developer profile.
     * All fields must be provided — missing fields are set to null.
     *
     * @param id The developer's ID from the URL path
     * @param updatedDeveloper The replacement data from the request body
     * Response: 200 OK + updated developer, or 404 Not Found
     */
    @PutMapping("/{id}")
    public ResponseEntity<Developer> updateDeveloper(
            @PathVariable Long id,
            @RequestBody Developer updatedDeveloper) {

        if (!developerStore.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }

        // Preserve the ID and creation timestamp
        Developer existing = developerStore.get(id);
        updatedDeveloper.setId(id);
        updatedDeveloper.setCreatedAt(existing.getCreatedAt());

        developerStore.put(id, updatedDeveloper);

        return ResponseEntity.ok(updatedDeveloper);
    }

    // ─── PATCH Update Developer (Partial) ────────────────────────

    /**
     * PATCH /api/v1/developers/{id}
     * Updates only the provided fields. Absent fields remain unchanged.
     *
     * @param id The developer's ID from the URL path
     * @param updates A map of field names to new values
     * Response: 200 OK + updated developer, or 404 Not Found
     */
    @PatchMapping("/{id}")
    public ResponseEntity<Developer> patchDeveloper(
            @PathVariable Long id,
            @RequestBody Map<String, Object> updates) {

        Developer developer = developerStore.get(id);

        if (developer == null) {
            return ResponseEntity.notFound().build();
        }

        // Apply only the fields that were provided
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

    // ─── DELETE Developer ─────────────────────────────────────────

    /**
     * DELETE /api/v1/developers/{id}
     * Deletes a developer profile.
     *
     * Response: 204 No Content (success), or 404 Not Found
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDeveloper(@PathVariable Long id) {
        if (!developerStore.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }

        developerStore.remove(id);

        // 204 No Content — success, nothing to return
        return ResponseEntity.noContent().build();
    }

    // ─── GET Search Developers ────────────────────────────────────

    /**
     * GET /api/v1/developers/search
     * Searches developers by skill and/or name.
     *
     * @param skill Optional skill to filter by (case-insensitive)
     * @param name  Optional name fragment to filter by (case-insensitive)
     * Response: 200 OK + filtered list of developers
     *
     * Example: GET /api/v1/developers/search?skill=Java&name=riya
     */
    @GetMapping("/search")
    public ResponseEntity<List<Developer>> searchDevelopers(
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) String name) {

        List<Developer> results = new ArrayList<>(developerStore.values());

        // Filter by skill if provided
        if (skill != null && !skill.isBlank()) {
            results = results.stream()
                .filter(d -> d.getSkills() != null &&
                             d.getSkills().stream()
                              .anyMatch(s -> s.equalsIgnoreCase(skill)))
                .collect(Collectors.toList());
        }

        // Filter by name if provided
        if (name != null && !name.isBlank()) {
            String nameLower = name.toLowerCase();
            results = results.stream()
                .filter(d -> d.getName() != null &&
                             d.getName().toLowerCase().contains(nameLower))
                .collect(Collectors.toList());
        }

        return ResponseEntity.ok(results);
    }

    // ─── GET Developer Skills ─────────────────────────────────────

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
}
```

---

## 8. How Jackson Serializes Java Objects to JSON

**Jackson** is the JSON library that Spring Boot includes by default. It automatically:
- Converts Java objects → JSON strings (serialization) when you return them from a controller
- Converts JSON strings → Java objects (deserialization) when you use `@RequestBody`

### Serialization Rules Jackson Follows

```java
// Java class
public class Developer {
    private Long id = 1L;
    private String name = "Riya";
    private List<String> skills = List.of("Java", "Spring");
    private LocalDateTime createdAt = LocalDateTime.now();
}

// Jackson produces:
{
  "id": 1,
  "name": "Riya",
  "skills": ["Java", "Spring"],
  "createdAt": "2024-01-15T10:30:15.123"
}
```

**Key rules:**
- Field names become JSON keys (camelCase by default)
- `null` fields are included as `null` unless configured otherwise
- Jackson uses **getters** for serialization — every field needs a `getXxx()` method
- Jackson uses **setters** for deserialization — every field needs a `setXxx()` method

### Common Jackson Configuration

In `application.properties`:
```properties
# Don't include null fields in JSON output
spring.jackson.default-property-inclusion=non_null

# Format dates as ISO strings (not timestamps)
spring.jackson.serialization.write-dates-as-timestamps=false

# Pretty-print JSON (development only)
spring.jackson.serialization.indent-output=true
```

---

## 9. Testing the API with Postman

### Setting Up Postman

Import these requests or create them manually.

**Create a Developer:**
```
Method: POST
URL:    http://localhost:8080/api/v1/developers
Headers:
  Content-Type: application/json

Body (raw JSON):
{
  "name": "Riya Sharma",
  "email": "riya@devconnect.io",
  "bio": "Full-stack developer passionate about open source",
  "skills": ["Java", "Spring Boot", "React", "PostgreSQL"],
  "githubUrl": "https://github.com/riya"
}

Expected Response: 201 Created
{
  "id": 1,
  "name": "Riya Sharma",
  "email": "riya@devconnect.io",
  ...
}
```

**Get All Developers:**
```
Method: GET
URL:    http://localhost:8080/api/v1/developers

Expected Response: 200 OK
[ { "id": 1, "name": "Riya Sharma", ... } ]
```

**Get by ID:**
```
Method: GET
URL:    http://localhost:8080/api/v1/developers/1

Expected Response: 200 OK with developer
```

**Non-existent ID:**
```
Method: GET
URL:    http://localhost:8080/api/v1/developers/999

Expected Response: 404 Not Found
```

**Search by skill:**
```
Method: GET
URL:    http://localhost:8080/api/v1/developers/search?skill=Java

Expected Response: 200 OK with Riya's profile
```

**Update (PATCH):**
```
Method: PATCH
URL:    http://localhost:8080/api/v1/developers/1
Body:
{
  "bio": "Updated bio: Backend engineer at DevConnect"
}

Expected Response: 200 OK with updated developer
```

**Delete:**
```
Method: DELETE
URL:    http://localhost:8080/api/v1/developers/1

Expected Response: 204 No Content
```

---

## 10. The Deliberate Bug: Data Loss

Now do this sequence:

1. `POST /api/v1/developers` — create Riya's profile. Note she gets `"id": 1`.
2. `GET /api/v1/developers` — confirm she's there.
3. Stop the Spring Boot application (Ctrl+C).
4. Restart the application.
5. `GET /api/v1/developers` — the list is empty. Riya is gone.

**Why?** Our `developerStore` is a `ConcurrentHashMap` that exists in the Java process's heap memory. When the JVM shuts down, heap memory is cleared. The HashMap ceases to exist.

**This is the fundamental problem with in-memory storage:** it is temporary, tied to the process lifetime, cannot be shared across multiple server instances, and cannot be queried efficiently at scale.

We deliberately built this today so you feel the pain. Lecture 4 will fix it permanently using Spring Data JPA and a real database.

---

## 11. Content Negotiation

By default, Spring Boot returns JSON. But the client can request a different format using the `Accept` header:

```
Accept: application/json     → Jackson returns JSON (default)
Accept: application/xml      → if jackson-dataformat-xml is on classpath, returns XML
Accept: text/plain           → if the return type is String, returns plain text
```

For DevConnect, we always work with JSON. In Postman, always set:
```
Content-Type: application/json   (on POST/PUT/PATCH — telling server what we're sending)
Accept: application/json         (telling server what we want back)
```

---

## 12. Common Mistakes

### Mistake 1: `@PathVariable` name mismatch

```java
// WRONG — variable name in path is {id} but parameter name is developerId
@GetMapping("/{id}")
public Developer getById(@PathVariable Long developerId) { ... }
// Spring cannot match {id} to developerId — use @PathVariable("id")

// CORRECT — names match automatically
@GetMapping("/{id}")
public Developer getById(@PathVariable Long id) { ... }

// ALSO CORRECT — explicit name binding
@GetMapping("/{id}")
public Developer getById(@PathVariable("id") Long developerId) { ... }
```

### Mistake 2: Missing `Content-Type` header on POST

```
POST /api/v1/developers
Body: {"name": "Riya"}
← No Content-Type header

Server response: 415 Unsupported Media Type
```

Always set `Content-Type: application/json` when sending a JSON body.

### Mistake 3: Returning wrong status codes

```java
// WRONG — returning 200 for a creation
@PostMapping
public ResponseEntity<Developer> create(@RequestBody Developer dev) {
    Developer saved = store(dev);
    return ResponseEntity.ok(saved); // Should be 201 Created!
}

// CORRECT
return ResponseEntity.status(HttpStatus.CREATED).body(saved);
```

### Mistake 4: Not handling null bodies

```java
@GetMapping("/{id}")
public ResponseEntity<Developer> getById(@PathVariable Long id) {
    Developer dev = developerStore.get(id);
    return ResponseEntity.ok(dev); // If dev is null, returns 200 with null body
    // Client gets: null — not a 404!

    // CORRECT:
    if (dev == null) return ResponseEntity.notFound().build();
    return ResponseEntity.ok(dev);
}
```

### Mistake 5: Verbs in URL paths

```
WRONG:  POST /api/v1/createDeveloper
WRONG:  GET  /api/v1/getDeveloperById/1
WRONG:  DELETE /api/v1/removeDeveloper/1

CORRECT: POST   /api/v1/developers
CORRECT: GET    /api/v1/developers/1
CORRECT: DELETE /api/v1/developers/1
```

The HTTP method IS the verb. The URL is the noun (resource).

---

## 13. What We Built

At the end of this lecture, DevConnect has:
- A complete in-memory CRUD API for developer profiles
- Proper HTTP method usage (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`)
- Correct status codes (200, 201, 204, 404, 409)
- Search by skill and name via query parameters
- Path variable extraction for ID-based lookups
- Request body deserialization for create/update operations

**What is still missing:** Everything is in one class. Business logic, data storage, and HTTP handling are mixed together. The controller is already large. Lecture 3 separates these concerns.

---

## 📝 Assignment — Feature Tickets

### Required
**TICKET-004:** Add `PATCH /api/v1/developers/{id}/skills` endpoint that accepts `{"skills": ["Java", "Python"]}` and completely replaces the developer's skill list.

**TICKET-005:** Add `POST /api/v1/developers/{id}/skills` endpoint that accepts `{"skill": "Kubernetes"}` and adds a single skill without replacing existing ones. If the skill already exists (case-insensitive), return `409 Conflict`.

### Stretch Goal
**TICKET-006:** Add `GET /api/v1/developers?sort=name&order=asc` that returns all developers sorted alphabetically by name (ascending or descending based on the `order` parameter, defaulting to ascending).

---

## 📚 Definitions Summary

| Term | Definition |
|------|-----------|
| **REST** | Architectural style for APIs: stateless, resource-based, uniform interface |
| **Resource** | A data entity identified by a URL (e.g., a developer profile) |
| **Endpoint** | A specific URL + HTTP method combination |
| **HTTP Method** | The verb: GET (read), POST (create), PUT (replace), PATCH (partial update), DELETE |
| **Idempotent** | The same call multiple times produces the same result |
| **`@RequestMapping`** | Maps a class or method to a URL pattern |
| **`@PathVariable`** | Extracts a value from the URL path (e.g., `{id}`) |
| **`@RequestParam`** | Extracts a value from the query string (e.g., `?skill=Java`) |
| **`@RequestBody`** | Deserializes the request JSON body into a Java object |
| **`ResponseEntity`** | Wrapper that gives full control over HTTP response: status, headers, body |
| **Jackson** | JSON library bundled with Spring Boot for Java ↔ JSON conversion |
| **Content-Type** | HTTP header declaring the format of the request body |
| **Status Code** | 3-digit number in HTTP response indicating success (2xx) or failure (4xx, 5xx) |
