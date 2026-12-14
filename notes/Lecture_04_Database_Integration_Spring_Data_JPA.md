# Lecture 4: Database Integration with Spring Data JPA
### DevConnect | Module 1 — Spring Boot Foundations

---

## 🎯 Learning Objectives

By the end of this lecture, you will be able to:
1. Explain the role of a relational database in a backend application
2. Define ORM and explain what Hibernate does
3. Convert a Java class into a JPA entity using `@Entity`, `@Id`, `@GeneratedValue`, `@Column`
4. Create a repository interface using `JpaRepository`
5. Configure Spring Data JPA with PostgreSQL via `application.properties`
6. Understand `ddl-auto` settings and when to use each
7. Replace DevConnect's in-memory store with real database persistence

---

## 1. The Product Problem: Data Loss Crisis

Every time we restart DevConnect's server, all developer profiles vanish. This happens because our `ConcurrentHashMap` lives in the Java process's heap memory — when the JVM stops, memory is cleared.

Consider what this means for a real product:
- Users register on DevConnect
- Server is restarted for a bug fix deployment
- All user profiles are gone
- Users cannot log in — their data does not exist

No production system can work this way. We need **persistent storage** — data that survives server restarts, scales independently of the application, and supports efficient querying.

The solution is a **relational database** connected via **Spring Data JPA**.

---

## 2. Relational Databases: The Foundation

### What Is a Relational Database?

A **relational database** organizes data into **tables** (also called relations). Each table has rows (records) and columns (fields). Tables can be related to each other through **foreign keys**.

```
developers table:
┌────┬──────────────┬───────────────────┬───────────────────────┐
│ id │ name         │ email             │ bio                   │
├────┼──────────────┼───────────────────┼───────────────────────┤
│  1 │ Riya Sharma  │ riya@example.com  │ Backend engineer      │
│  2 │ Arjun Patel  │ arjun@example.com │ Full stack developer  │
└────┴──────────────┴───────────────────┴───────────────────────┘

projects table:
┌────┬────────────────────┬───────────┬──────────────────────────┐
│ id │ title              │ status    │ owner_id (FK→developers) │
├────┼────────────────────┼───────────┼──────────────────────────┤
│  1 │ OpenSource Tracker │ OPEN      │ 1 (Riya's project)       │
│  2 │ DevBlog Platform   │ IN_PROG   │ 2 (Arjun's project)      │
└────┴────────────────────┴───────────┴──────────────────────────┘
```

### SQL vs NoSQL

| | SQL (Relational) | NoSQL |
|--|-----------------|-------|
| **Examples** | PostgreSQL, MySQL, H2 | MongoDB, Redis, Cassandra |
| **Data structure** | Tables with fixed schema | Documents, key-value, graphs |
| **Relationships** | Native via foreign keys and JOINs | Manual (embedded or referenced) |
| **Consistency** | ACID transactions guaranteed | Often eventual consistency |
| **Querying** | Powerful SQL with JOINs and aggregations | Limited (varies by type) |
| **Best for** | Structured, relational data | Flexible schemas, high-volume |

**Why relational for DevConnect?** Our data has clear relationships — developers belong to projects, projects have skills, developers send join requests to projects. SQL handles all of this natively and efficiently.

---

## 3. Object-Relational Mapping (ORM)

### The Impedance Mismatch Problem

Our backend code uses **Java objects**. Our database stores **rows in tables**. These are fundamentally different structures:

```
Java object:                    Database row:
─────────────                   ─────────────
Developer object                developers table
  Long id           →             id BIGINT PRIMARY KEY
  String name       →             name VARCHAR(255)
  String email      →             email VARCHAR(255) UNIQUE
  LocalDateTime     →             created_at TIMESTAMP
```

Without ORM, you would write SQL manually:
```java
// Without ORM — painful, error-prone, SQL injection risk
PreparedStatement ps = connection.prepareStatement(
    "INSERT INTO developers (name, email, bio) VALUES (?, ?, ?)"
);
ps.setString(1, developer.getName());
ps.setString(2, developer.getEmail());
ps.setString(3, developer.getBio());
ps.executeUpdate();
ResultSet rs = connection.executeQuery("SELECT * FROM developers WHERE id = ?");
Developer d = new Developer();
d.setId(rs.getLong("id"));
d.setName(rs.getString("name"));
// ... 20 more lines
```

### Definition of ORM

**Object-Relational Mapping (ORM)** is a technique that automatically translates between object-oriented programming objects and relational database tables. You write Java, ORM generates and executes SQL.

### Hibernate

**Hibernate** is the most widely used Java ORM framework. It:
- Translates Java objects into SQL INSERT, UPDATE, DELETE statements
- Translates SQL ResultSets into Java objects
- Manages connections and transactions
- Generates database schemas from entity class definitions

**Spring Data JPA** is the Spring abstraction layer over Hibernate (and other JPA providers). JPA (Java Persistence API) is the standard specification; Hibernate is the most common implementation.

```
Your Code
    ↓
Spring Data JPA (abstraction)
    ↓
JPA (specification: javax.persistence / jakarta.persistence)
    ↓
Hibernate (implementation)
    ↓
JDBC
    ↓
PostgreSQL Driver
    ↓
PostgreSQL Database
```

---

## 4. Setting Up the Database

### PostgreSQL Installation

For this lecture, you need PostgreSQL running locally. Options:

**Option A: Docker (recommended):**
```bash
docker run --name devconnect-db \
  -e POSTGRES_DB=devconnect \
  -e POSTGRES_USER=devconnect_user \
  -e POSTGRES_PASSWORD=devconnect_pass \
  -p 5432:5432 \
  -d postgres:15-alpine
```

**Option B: Install PostgreSQL directly:**
Download from https://www.postgresql.org/download/ and run:
```sql
CREATE DATABASE devconnect;
CREATE USER devconnect_user WITH PASSWORD 'devconnect_pass';
GRANT ALL PRIVILEGES ON DATABASE devconnect TO devconnect_user;
```

**Option C: H2 In-Memory Database (simplest for development):**
No installation needed — H2 runs inside your Java process. Data is lost on restart (useful for testing; we'll use it later in Lecture 17). For this lecture, we use PostgreSQL.

### Add Maven Dependencies

Update `pom.xml`:

```xml
<!-- Spring Data JPA: JPA specification + Hibernate ORM + transaction management -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>

<!-- PostgreSQL JDBC Driver: allows Java to speak PostgreSQL's protocol -->
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
    <!-- scope=runtime: needed at runtime, not at compile time -->
</dependency>
```

Reload Maven after saving `pom.xml`.

### Configure application.properties

```properties
# ─── Database Connection ──────────────────────────────────────────
spring.datasource.url=jdbc:postgresql://localhost:5432/devconnect
spring.datasource.username=devconnect_user
spring.datasource.password=devconnect_pass
spring.datasource.driver-class-name=org.postgresql.Driver

# ─── Connection Pool (HikariCP — Spring Boot's default) ──────────
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=2
spring.datasource.hikari.connection-timeout=30000

# ─── JPA / Hibernate Settings ─────────────────────────────────────
# Controls how Hibernate handles the database schema:
#   create      → Drop and recreate all tables on startup (DEV ONLY)
#   create-drop → Like create, also drops on shutdown (test suites)
#   update      → Add new columns/tables, don't drop existing (development)
#   validate    → Verify schema matches entities, crash if not (production)
#   none        → Hibernate does nothing to schema (production with migrations)
spring.jpa.hibernate.ddl-auto=update

# Show the SQL Hibernate generates in the console (development)
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# Database dialect — tells Hibernate which SQL flavor to use
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
```

> **Warning:** NEVER use `ddl-auto=create` in production. It drops your entire database schema on every startup, deleting all data.

---

## 5. JPA Entities: Mapping Java to Tables

### Definition

A **JPA Entity** is a Java class annotated with `@Entity` that maps to a database table. Each field in the class (annotated with column metadata) maps to a column.

### Converting Developer to an Entity

**Before (plain POJO):**
```java
public class Developer { ... }  // no database mapping
```

**After (JPA entity):**

**`src/main/java/com/devconnect/model/Developer.java`**

```java
package com.devconnect.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Developer is a JPA entity mapped to the "developers" table.
 * Hibernate will create/manage this table based on our annotations.
 */
@Entity                           // Required: marks this class as a JPA entity
@Table(name = "developers",       // Optional: specifies table name
       uniqueConstraints = {
           @UniqueConstraint(columnNames = "email",
                             name = "uk_developers_email")
       })
public class Developer {

    @Id                                              // Marks this as the primary key
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // DB auto-increments the ID
    private Long id;

    @Column(name = "name",
            nullable = false,    // NOT NULL constraint
            length = 100)        // VARCHAR(100)
    private String name;

    @Column(name = "email",
            nullable = false,
            unique = true,       // Unique constraint (alternative to @Table uniqueConstraints)
            length = 255)
    private String email;

    @Column(name = "bio",
            length = 1000)       // VARCHAR(1000), nullable by default
    private String bio;

    @Column(name = "github_url")
    private String githubUrl;

    @Column(name = "linkedin_url")
    private String linkedinUrl;

    // ElementCollection stores List<String> in a separate table:
    // developer_skills (developer_id, skills)
    // We'll upgrade this to a proper Skill entity in Lecture 5
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
        name = "developer_skills",
        joinColumns = @JoinColumn(name = "developer_id")
    )
    @Column(name = "skill")
    private List<String> skills = new ArrayList<>();

    @Column(name = "created_at", updatable = false)  // updatable=false: never change on update
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ─── Lifecycle Callbacks ──────────────────────────────────────

    @PrePersist   // Called automatically BEFORE first save (INSERT)
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate    // Called automatically BEFORE every update (UPDATE)
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ─── Constructors ────────────────────────────────────────────

    public Developer() {}    // Required by JPA — must have no-arg constructor

    public Developer(String name, String email) {
        this.name = name;
        this.email = email;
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
    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }
    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
```

### JPA Annotation Reference

| Annotation | Description |
|-----------|-------------|
| `@Entity` | Required. Marks a class as a JPA entity (mapped to a DB table). |
| `@Table(name="...")` | Specifies the table name. Default: class name in lowercase. |
| `@Id` | Marks the primary key field. Every entity needs exactly one. |
| `@GeneratedValue(strategy=IDENTITY)` | DB auto-increments this field. |
| `@Column(...)` | Customizes a column: name, nullable, length, unique. |
| `@ElementCollection` | Maps a collection of basic types (String, Integer) to a separate table. |
| `@PrePersist` | Lifecycle callback — called before first INSERT. |
| `@PreUpdate` | Lifecycle callback — called before every UPDATE. |

### GenerationType Strategies

```java
@GeneratedValue(strategy = GenerationType.IDENTITY)
// DB auto-increments: 1, 2, 3... (most common for PostgreSQL/MySQL)

@GeneratedValue(strategy = GenerationType.SEQUENCE)
// Uses a DB sequence (more efficient for batch inserts in PostgreSQL)

@GeneratedValue(strategy = GenerationType.UUID)
// Generates a random UUID string (Spring Boot 6.x+)
// Good for distributed systems where sequential IDs expose business data
```

---

## 6. Spring Data JPA Repository

### Definition

A **Repository** in Spring Data JPA is a Java interface that extends `JpaRepository<Entity, ID>`. Spring automatically generates a full implementation at runtime — no SQL or implementation code needed.

### Creating the Developer Repository

**`src/main/java/com/devconnect/repository/DeveloperRepository.java`**

```java
package com.devconnect.repository;

import com.devconnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * DeveloperRepository provides all database operations for Developer entities.
 *
 * JpaRepository<Developer, Long> means:
 *   - Developer: the entity type this repository manages
 *   - Long: the type of the entity's @Id field
 *
 * Spring Data JPA auto-generates the implementation at startup.
 * We write ZERO SQL for standard CRUD operations.
 */
@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    // ─── Methods Inherited from JpaRepository ────────────────────
    // These are automatically available — no implementation needed:
    //
    // Developer save(Developer developer)        → INSERT or UPDATE
    // Optional<Developer> findById(Long id)      → SELECT WHERE id = ?
    // List<Developer> findAll()                  → SELECT * FROM developers
    // Page<Developer> findAll(Pageable pageable) → paginated SELECT
    // void deleteById(Long id)                   → DELETE WHERE id = ?
    // boolean existsById(Long id)                → SELECT COUNT WHERE id = ?
    // long count()                               → SELECT COUNT(*)
    // void deleteAll()                           → DELETE all rows

    // ─── Derived Query Methods ────────────────────────────────────
    // Spring reads the method NAME and generates SQL automatically.
    // This is called "Query Method Derivation".

    /**
     * Derived query: SELECT * FROM developers WHERE email = ?
     * Spring parses: findBy → WHERE, Email → email column
     */
    Optional<Developer> findByEmail(String email);

    /**
     * Derived query: SELECT * FROM developers WHERE email = ? (case insensitive)
     * IgnoreCase → LOWER(email) = LOWER(?)
     */
    Optional<Developer> findByEmailIgnoreCase(String email);

    /**
     * Derived query: SELECT * FROM developers WHERE LOWER(name) LIKE LOWER('%?%')
     */
    List<Developer> findByNameContainingIgnoreCase(String name);

    /**
     * Derived query: SELECT * FROM developers WHERE email = ? AND name = ?
     */
    Optional<Developer> findByEmailAndName(String email, String name);

    /**
     * Custom JPQL query for skill-based search.
     * JPQL (Java Persistence Query Language) uses entity class names and field names,
     * not table/column names.
     *
     * This query:
     *   - Selects distinct Developer objects
     *   - Joins on the skills collection
     *   - Filters where skill name matches (case insensitive)
     */
    @Query("SELECT DISTINCT d FROM Developer d " +
           "JOIN d.skills s " +
           "WHERE LOWER(s) = LOWER(:skillName)")
    List<Developer> findBySkillName(@Param("skillName") String skillName);

    /**
     * Native SQL query (using actual table/column names, not entity names).
     * Use when JPQL can't express what you need.
     */
    @Query(value = "SELECT * FROM developers WHERE created_at > NOW() - INTERVAL '7 days'",
           nativeQuery = true)
    List<Developer> findRecentlyJoined();

    // More derived query examples (not all implemented — for reference):
    // List<Developer> findTop5ByOrderByCreatedAtDesc();          → newest 5
    // long countByName(String name);                             → count by name
    // boolean existsByEmail(String email);                       → exists check
    // List<Developer> findByCreatedAtAfter(LocalDateTime date);  → after a date
}
```

### How Derived Queries Work

Spring Data parses method names following this grammar:

```
findBy[Condition][And/Or][Condition]...[OrderBy][Field][Asc/Desc]

Keywords:
  findBy, readBy, queryBy, getBy → SELECT WHERE
  countBy                         → SELECT COUNT WHERE
  existsBy                        → SELECT COUNT > 0
  deleteBy                        → DELETE WHERE

Condition operators:
  Containing      → LIKE '%value%'
  StartingWith    → LIKE 'value%'
  EndingWith      → LIKE '%value'
  IgnoreCase      → LOWER(field) = LOWER(value)
  Between         → field BETWEEN a AND b
  LessThan        → field < value
  GreaterThan     → field > value
  IsNull          → field IS NULL
  In              → field IN (...)
  OrderBy...Asc   → ORDER BY field ASC
  OrderBy...Desc  → ORDER BY field DESC
  Top5 / First5   → LIMIT 5
```

---

## 7. Updating the Service to Use the Repository

Now replace the `ConcurrentHashMap` in `DeveloperServiceImpl` with real database calls:

**`src/main/java/com/devconnect/service/impl/DeveloperServiceImpl.java`**

```java
package com.devconnect.service.impl;

import com.devconnect.model.Developer;
import com.devconnect.repository.DeveloperRepository;
import com.devconnect.service.DeveloperService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * DeveloperServiceImpl now uses DeveloperRepository for all data operations.
 * No more in-memory HashMap — data is persisted to PostgreSQL.
 */
@Service
public class DeveloperServiceImpl implements DeveloperService {

    // Constructor injection — Spring provides the DeveloperRepository bean
    private final DeveloperRepository developerRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository) {
        this.developerRepository = developerRepository;
    }

    @Override
    public List<Developer> getAllDevelopers() {
        return developerRepository.findAll();
        // Hibernate generates: SELECT * FROM developers
    }

    @Override
    public Optional<Developer> getDeveloperById(Long id) {
        return developerRepository.findById(id);
        // Hibernate generates: SELECT * FROM developers WHERE id = ?
    }

    @Override
    public Developer createDeveloper(Developer developer) {
        // Business Rule: email must be unique
        if (developerRepository.findByEmailIgnoreCase(developer.getEmail()).isPresent()) {
            throw new RuntimeException("Email already registered: " + developer.getEmail());
        }

        // save() generates INSERT INTO developers (...) VALUES (...)
        // Hibernate also calls the @PrePersist method to set createdAt
        return developerRepository.save(developer);

        // Note: we no longer set ID manually — the DB assigns it
        // Note: we no longer set createdAt manually — @PrePersist does it
    }

    @Override
    public Developer updateDeveloper(Long id, Developer updatedDeveloper) {
        // existsById generates: SELECT COUNT(*) FROM developers WHERE id = ?
        if (!developerRepository.existsById(id)) {
            throw new RuntimeException("Developer not found: " + id);
        }

        // Set the ID so Hibernate knows to UPDATE not INSERT
        updatedDeveloper.setId(id);

        // save() with existing ID generates: UPDATE developers SET ... WHERE id = ?
        return developerRepository.save(updatedDeveloper);
    }

    @Override
    public void deleteDeveloper(Long id) {
        if (!developerRepository.existsById(id)) {
            throw new RuntimeException("Developer not found: " + id);
        }
        developerRepository.deleteById(id);
        // Hibernate generates: DELETE FROM developers WHERE id = ?
    }

    @Override
    public List<Developer> searchBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return getAllDevelopers();
        }
        return developerRepository.findBySkillName(skill);
    }

    @Override
    public List<Developer> searchByName(String name) {
        if (name == null || name.isBlank()) {
            return getAllDevelopers();
        }
        return developerRepository.findByNameContainingIgnoreCase(name);
    }
}
```

The controller requires **no changes** — this is the power of layered architecture. The controller still calls `developerService.createDeveloper(developer)`. It doesn't know or care that the implementation changed from HashMap to PostgreSQL.

---

## 8. How `save()` Knows INSERT vs UPDATE

JPA's `save()` method uses the entity's `@Id` field to decide:

```
save(developer) where developer.getId() == null
→ Hibernate performs INSERT
→ Database generates the ID and returns it
→ The returned Developer object has the generated ID

save(developer) where developer.getId() == 5L
→ Hibernate performs UPDATE WHERE id = 5
```

This is why we call `updatedDeveloper.setId(id)` before saving in the update method — to signal Hibernate that this is an update to an existing record.

---

## 9. SQL Generated by Hibernate

With `spring.jpa.show-sql=true`, the console shows every SQL query:

```sql
-- createDeveloper:
INSERT INTO developers (bio, created_at, email, github_url, linkedin_url, name, updated_at)
VALUES (?, ?, ?, ?, ?, ?, ?)

-- getDeveloperById:
SELECT d.id, d.bio, d.created_at, d.email, d.github_url, d.linkedin_url, d.name, d.updated_at
FROM developers d WHERE d.id = ?

-- getAllDevelopers:
SELECT d.id, d.bio, d.created_at, d.email, d.github_url, d.linkedin_url, d.name, d.updated_at
FROM developers d

-- updateDeveloper:
UPDATE developers
SET bio=?, email=?, github_url=?, linkedin_url=?, name=?, updated_at=?
WHERE id=?

-- deleteDeveloper:
DELETE FROM developers WHERE id=?
```

Study these queries. Understanding what Hibernate generates is crucial for debugging performance problems and unexpected behavior.

---

## 10. Verifying Persistence

Start the application and run this test:

1. `POST /api/v1/developers` — create Riya's profile
2. `GET /api/v1/developers` — confirm she's there (id=1)
3. Stop the server (Ctrl+C)
4. Restart the server
5. `GET /api/v1/developers` — Riya's profile is still there!

The data-loss bug is fixed. Data now lives in PostgreSQL, independent of the Java process lifecycle.

You can also verify directly in the database:
```bash
# Connect to PostgreSQL
psql -U devconnect_user -d devconnect

# Query the table Hibernate created
SELECT * FROM developers;
SELECT * FROM developer_skills;
```

---

## 11. Database Schema Created by Hibernate

With `ddl-auto=update`, Hibernate creates these tables on startup:

```sql
-- Created from the Developer @Entity:
CREATE TABLE developers (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(255) NOT NULL UNIQUE,
    bio         VARCHAR(1000),
    github_url  VARCHAR(255),
    linkedin_url VARCHAR(255),
    created_at  TIMESTAMP,
    updated_at  TIMESTAMP
);

-- Created from @ElementCollection for skills:
CREATE TABLE developer_skills (
    developer_id BIGINT NOT NULL REFERENCES developers(id),
    skill        VARCHAR(255)
);
```

---

## 12. Common Mistakes

### Mistake 1: Missing no-arg constructor

```java
// WRONG: JPA requires a no-argument constructor to instantiate entities
@Entity
public class Developer {
    public Developer(String name, String email) { ... }
    // No Developer() constructor — Hibernate throws InstantiationException
}

// CORRECT: always provide both
@Entity
public class Developer {
    public Developer() {}  // Required by JPA
    public Developer(String name, String email) { ... }
}
```

### Mistake 2: `ddl-auto=create` in production

```properties
# DEV ONLY
spring.jpa.hibernate.ddl-auto=create
# This DROPS the developers table and recreates it on every startup
# → Every restart wipes all your data
# → NEVER use in production

# PRODUCTION: use validate or none
spring.jpa.hibernate.ddl-auto=validate
```

### Mistake 3: Calling `save()` without setting ID for updates

```java
// WRONG: if updatedDeveloper doesn't have an ID, this performs INSERT
developerRepository.save(updatedDeveloper);

// CORRECT: set the ID before saving so Hibernate knows to UPDATE
updatedDeveloper.setId(id);
developerRepository.save(updatedDeveloper);
```

### Mistake 4: Fetching all data and filtering in Java

```java
// WRONG: fetches all 50,000 developers from DB, filters in memory
List<Developer> all = developerRepository.findAll();
return all.stream()
    .filter(d -> d.getName().contains(name))
    .toList();

// CORRECT: filter at the database level
return developerRepository.findByNameContainingIgnoreCase(name);
// Generates: SELECT ... FROM developers WHERE LOWER(name) LIKE LOWER('%?%')
```

### Mistake 5: Ignoring the `show-sql` output

During development, always watch the console for SQL queries. If you see 50 queries when you expected 1, you have an N+1 problem (covered in Lecture 5).

---

## 13. What We Built

After this lecture, DevConnect has:
- A real PostgreSQL database storing developer profiles
- JPA entity `Developer` with proper column mappings and lifecycle callbacks
- `DeveloperRepository` with zero-SQL CRUD, derived queries, and custom JPQL
- `DeveloperServiceImpl` fully migrated from HashMap to database
- Data that survives server restarts

---

## 📝 Assignment — Feature Tickets

### Required
**TICKET-010:** Create the `Project` JPA entity with fields: `id` (auto-generated), `title` (NOT NULL, max 200 chars), `description` (max 2000 chars), `status` (VARCHAR, NOT NULL, default "OPEN"), `ownerId` (Long), `createdAt`, `updatedAt`. Use `@PrePersist` and `@PreUpdate` lifecycle callbacks.

**TICKET-011:** Create `ProjectRepository` extending `JpaRepository<Project, Long>`. Add derived query methods: `findByStatus(String status)`, `findByOwnerId(Long ownerId)`.

**TICKET-012:** Wire `ProjectRepository` into `ProjectServiceImpl` and verify create/read/delete via Postman confirm data survives server restart.

### Stretch Goal
**TICKET-013:** With `show-sql=true` enabled, create a developer, fetch all developers, fetch by ID, update, and delete. Copy all generated SQL statements into your notes. Study each one and explain what it does.

---

## 📚 Definitions Summary

| Term | Definition |
|------|-----------|
| **Relational Database** | Data organized in tables with relationships via foreign keys |
| **ORM** | Object-Relational Mapping: automatic translation between Java objects and DB tables |
| **Hibernate** | The most popular Java ORM implementation, used under Spring Data JPA |
| **JPA** | Java Persistence API — the specification Hibernate implements |
| **Entity** | A Java class annotated with `@Entity` that maps to a database table |
| **`@Entity`** | Marks a class as a JPA-managed database entity |
| **`@Id`** | Marks the primary key field |
| **`@GeneratedValue`** | Tells Hibernate the DB generates the primary key (auto-increment) |
| **`@Column`** | Customizes a field's database column (name, nullable, length, unique) |
| **`@PrePersist`** | Lifecycle callback invoked before the first INSERT |
| **`@PreUpdate`** | Lifecycle callback invoked before every UPDATE |
| **JpaRepository** | Spring Data interface providing full CRUD and query support |
| **Derived Query** | A repository method whose SQL is generated from its name |
| **JPQL** | Java Persistence Query Language — SQL-like but uses entity/field names |
| **ddl-auto** | Controls how Hibernate manages DB schema at startup |
