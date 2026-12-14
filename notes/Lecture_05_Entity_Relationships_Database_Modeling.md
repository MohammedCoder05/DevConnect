# Lecture 5: Entity Relationships and Database Modeling
### DevConnect | Module 2 — Data Modeling & API Engineering

---

## 🎯 Learning Objectives

By the end of this lecture, you will be able to:
1. Design an ER (Entity-Relationship) diagram for a real application
2. Map `@OneToOne`, `@OneToMany`, `@ManyToOne`, and `@ManyToMany` relationships in JPA
3. Understand the difference between the owning side and inverse side of a relationship
4. Configure cascading correctly to avoid accidental data deletion
5. Distinguish between `LAZY` and `EAGER` fetch types and when to use each
6. Diagnose and fix the LazyInitializationException
7. Understand and prevent the N+1 query problem

---

## 1. The Product Problem: DevConnect Needs Relationships

Our current `Developer` entity stores skills as `List<String>`. This means:
- We cannot query "how many developers know Java" efficiently
- We cannot add metadata to a skill (category, icon, description)
- Skills are duplicated across rows ("Java" stored 1000 times)

Similarly, projects need real owners (not just an `ownerId` Long field), and developers need to be members of projects.

The DevConnect data model has clear relationships:
- A developer can have many skills, and a skill can belong to many developers
- A developer can own many projects, but each project has one owner
- A project can have many member developers, each with a role

Today we model all of this correctly in JPA.

---

## 2. Entity-Relationship (ER) Diagram

Before writing any code, design the data model on a whiteboard.

```
┌─────────────────────┐              ┌─────────────────────┐
│      Developer      │──────────────│        Skill        │
│─────────────────────│   M    M     │─────────────────────│
│ id (PK)             │◄────────────►│ id (PK)             │
│ name                │   many-to-   │ name (UNIQUE)       │
│ email (UNIQUE)      │   many via   │ category            │
│ bio                 │   join table │                     │
│ github_url          │              └─────────────────────┘
│ linkedin_url        │
│ created_at          │
└──────────┬──────────┘
           │ 1
           │ (one developer can own many projects)
           │ M
┌──────────▼──────────┐              ┌─────────────────────┐
│       Project       │──────────────│   ProjectMember     │
│─────────────────────│   1    M     │─────────────────────│
│ id (PK)             │◄────────────►│ id (PK)             │
│ title               │              │ project_id (FK)     │
│ description         │              │ developer_id (FK)   │
│ status (enum)       │              │ role (enum)         │
│ owner_id (FK→Dev)   │              │ joined_at           │
│ created_at          │              └─────────────────────┘
└──────────┬──────────┘
           │ M (projects can use many skills as tech stack)
           │ M
           │
    (join table: project_tech_stack)
```

---

## 3. JPA Relationship Types

### `@ManyToOne` — The "child" side

**Definition:** Many entities of this type are associated with one entity of another type. The `@ManyToOne` side holds the foreign key column in its table.

**Example:** Many projects belong to one developer (owner).

```java
// In Project entity:
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "owner_id",    // foreign key column in the projects table
            nullable = false)
private Developer owner;
```

**In the database:**
```sql
projects table:
  owner_id BIGINT NOT NULL REFERENCES developers(id)
```

### `@OneToMany` — The "parent" side

**Definition:** One entity is associated with many entities of another type. This side does NOT hold the foreign key — the foreign key lives in the child table.

**Example:** One developer owns many projects.

```java
// In Developer entity:
@OneToMany(
    mappedBy = "owner",          // "owner" = the field name in Project that owns the FK
    cascade = CascadeType.ALL,   // when Developer is saved/deleted, cascade to projects
    fetch = FetchType.LAZY       // don't load projects unless explicitly accessed
)
private List<Project> ownedProjects = new ArrayList<>();
```

> **Critical:** `mappedBy` tells JPA that the Project entity's `owner` field is the owning side (has the FK column). Without `mappedBy`, JPA creates two separate tables/columns for the relationship.

### `@ManyToMany` — Both sides

**Definition:** Many entities of type A are associated with many entities of type B. JPA manages a join table to store the associations.

**Example:** Developers have many skills; skills belong to many developers.

```java
// In Developer entity (owning side — defines the join table):
@ManyToMany(fetch = FetchType.LAZY)
@JoinTable(
    name = "developer_skills",                        // join table name
    joinColumns = @JoinColumn(name = "developer_id"), // FK pointing to this entity
    inverseJoinColumns = @JoinColumn(name = "skill_id") // FK pointing to the other entity
)
private List<Skill> skills = new ArrayList<>();

// In Skill entity (inverse side):
@ManyToMany(mappedBy = "skills")  // "skills" = field name in Developer
private List<Developer> developers = new ArrayList<>();
```

**In the database:**
```sql
developer_skills table:
  developer_id BIGINT REFERENCES developers(id)
  skill_id     BIGINT REFERENCES skills(id)
  PRIMARY KEY (developer_id, skill_id)
```

### `@OneToOne` — One-to-One

**Definition:** One entity is associated with exactly one entity of another type.

**Example:** A developer has one portfolio page.

```java
// In Developer entity:
@OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
@JoinColumn(name = "portfolio_id", unique = true)
private Portfolio portfolio;
```

---

## 4. Building the Full DevConnect Data Model

### Skill Entity

**`src/main/java/com/devconnect/model/Skill.java`**

```java
package com.devconnect.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "skills",
       uniqueConstraints = @UniqueConstraint(columnNames = "name",
                                             name = "uk_skills_name"))
public class Skill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;         // e.g., "Java", "Spring Boot", "React"

    @Column(length = 50)
    private String category;     // e.g., "Backend", "Frontend", "DevOps", "Database"

    // Inverse side of the M:M with Developer
    // @JsonIgnore prevents infinite recursion during JSON serialization:
    // Developer → skills → Skill → developers → Developer → ...
    @ManyToMany(mappedBy = "skills")
    @com.fasterxml.jackson.annotation.JsonIgnore
    private List<Developer> developers = new ArrayList<>();

    public Skill() {}

    public Skill(String name, String category) {
        this.name = name;
        this.category = category;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public List<Developer> getDevelopers() { return developers; }
}
```

### Updated Developer Entity

**`src/main/java/com/devconnect/model/Developer.java`** (updated)

```java
package com.devconnect.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "developers",
       uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class Developer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(length = 1000)
    private String bio;

    @Column(name = "github_url")
    private String githubUrl;

    @Column(name = "linkedin_url")
    private String linkedinUrl;

    // ─── Many-to-Many with Skill ──────────────────────────────────
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "developer_skills",
        joinColumns = @JoinColumn(name = "developer_id"),
        inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private List<Skill> skills = new ArrayList<>();

    // ─── One-to-Many with Project (owned projects) ────────────────
    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL)
    @JsonIgnore  // Prevent infinite recursion: Developer→Project→Developer→...
    private List<Project> ownedProjects = new ArrayList<>();

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Developer() {}

    // Getters and setters for all fields...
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
    public List<Skill> getSkills() { return skills; }
    public void setSkills(List<Skill> skills) { this.skills = skills; }
    public List<Project> getOwnedProjects() { return ownedProjects; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
```

### Project Entity

**`src/main/java/com/devconnect/model/Project.java`**

```java
package com.devconnect.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)    // store as "OPEN" not 0
    @Column(nullable = false, length = 20)
    private ProjectStatus status = ProjectStatus.OPEN;

    // ─── Many-to-One with Developer (owner) ──────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private Developer owner;

    // ─── Many-to-Many with Skill (tech stack) ────────────────────
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "project_tech_stack",
        joinColumns = @JoinColumn(name = "project_id"),
        inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private List<Skill> techStack = new ArrayList<>();

    // ─── One-to-Many with ProjectMember ───────────────────────────
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL)
    @JsonIgnore
    private List<ProjectMember> members = new ArrayList<>();

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    public Project() {}

    // Getters and setters...
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus status) { this.status = status; }
    public Developer getOwner() { return owner; }
    public void setOwner(Developer owner) { this.owner = owner; }
    public List<Skill> getTechStack() { return techStack; }
    public void setTechStack(List<Skill> techStack) { this.techStack = techStack; }
    public List<ProjectMember> getMembers() { return members; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
```

### ProjectStatus Enum

**`src/main/java/com/devconnect/model/ProjectStatus.java`**

```java
package com.devconnect.model;

public enum ProjectStatus {
    OPEN,           // accepting new members
    IN_PROGRESS,    // actively being worked on
    COMPLETED,      // project finished
    CANCELLED       // project abandoned
}
```

### ProjectMember Entity

**`src/main/java/com/devconnect/model/ProjectMember.java`**

```java
package com.devconnect.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "project_members",
       uniqueConstraints = @UniqueConstraint(
           columnNames = {"project_id", "developer_id"},
           name = "uk_project_member"
       ))
public class ProjectMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "developer_id", nullable = false)
    private Developer developer;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private MemberRole role = MemberRole.CONTRIBUTOR;

    @Column(name = "joined_at", updatable = false)
    private LocalDateTime joinedAt;

    @PrePersist
    protected void onCreate() { joinedAt = LocalDateTime.now(); }

    public ProjectMember() {}

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public Developer getDeveloper() { return developer; }
    public void setDeveloper(Developer developer) { this.developer = developer; }
    public MemberRole getRole() { return role; }
    public void setRole(MemberRole role) { this.role = role; }
    public LocalDateTime getJoinedAt() { return joinedAt; }
}
```

**`src/main/java/com/devconnect/model/MemberRole.java`**

```java
package com.devconnect.model;

public enum MemberRole {
    OWNER,
    CONTRIBUTOR
}
```

---

## 5. Cascade Types

**Cascading** defines what happens to associated entities when you perform an operation on the parent entity.

| CascadeType | Operation Cascaded |
|------------|-------------------|
| `PERSIST` | When you save the parent, also save its children |
| `MERGE` | When you merge (update) the parent, also merge children |
| `REMOVE` | When you delete the parent, also delete its children |
| `REFRESH` | When you refresh the parent from DB, also refresh children |
| `DETACH` | When you detach the parent from context, also detach children |
| `ALL` | All of the above |

**Usage guidance:**

```java
// Developer → ownedProjects: use ALL
// Reason: when a developer is deleted, their projects should also be deleted
@OneToMany(mappedBy = "owner", cascade = CascadeType.ALL)
private List<Project> ownedProjects;

// Developer → skills (M:M): DO NOT use REMOVE
// Reason: deleting a developer should NOT delete skills that other developers also have
@ManyToMany(fetch = FetchType.LAZY)  // no cascade for M:M
@JoinTable(...)
private List<Skill> skills;

// Project → members: use ALL
// Reason: when a project is deleted, its member records are meaningless
@OneToMany(mappedBy = "project", cascade = CascadeType.ALL)
private List<ProjectMember> members;
```

---

## 6. Fetch Types: LAZY vs EAGER

**Fetch type** controls WHEN Hibernate loads related data from the database.

### EAGER Loading

```java
@ManyToMany(fetch = FetchType.EAGER)
private List<Skill> skills;
```

When you load a `Developer`, Hibernate immediately loads ALL associated `Skill` objects in the same (or follow-up) query.

```
SELECT * FROM developers WHERE id = 1;
SELECT * FROM developer_skills WHERE developer_id = 1;
SELECT * FROM skills WHERE id IN (1, 2, 3);
```

**Problem:** If you fetch 100 developers and you don't need their skills, you're loading unnecessary data. This bloats memory and slows responses.

### LAZY Loading

```java
@ManyToMany(fetch = FetchType.LAZY)
private List<Skill> skills;
```

Hibernate loads the `Developer` first. Skills are loaded **only when you access `developer.getSkills()`**. Until then, Hibernate creates a proxy object.

```
SELECT * FROM developers WHERE id = 1;
// skills NOT loaded yet

developer.getSkills(); // NOW Hibernate fires another query:
SELECT * FROM developer_skills WHERE developer_id = 1;
SELECT * FROM skills WHERE id IN (1, 2, 3);
```

**Default fetch types:**
- `@OneToMany` and `@ManyToMany` → **LAZY** by default
- `@ManyToOne` and `@OneToOne` → **EAGER** by default

**Best practice:** Use LAZY for all collections. Only eagerly load when you always need the data.

---

## 7. The LazyInitializationException

The most common JPA error for beginners:

```
org.hibernate.LazyInitializationException:
failed to lazily initialize a collection of role:
com.devconnect.model.Developer.skills,
could not initialize proxy - no Session
```

**Cause:** You accessed a lazy-loaded collection OUTSIDE of a Hibernate session (transaction).

```java
// This is the problematic pattern:
public Developer getDeveloper(Long id) {
    return developerRepository.findById(id).get();
    // At this point: Hibernate session is CLOSED
}

// Later, in the controller:
Developer dev = service.getDeveloper(1L);
dev.getSkills(); // BOOM: LazyInitializationException
// The Hibernate session is gone — cannot load skills now
```

**Fix 1: Keep the session open — use `@Transactional`**

```java
@Transactional  // Keeps the Hibernate session open for the method's duration
public Developer getDeveloper(Long id) {
    Developer dev = developerRepository.findById(id).orElseThrow();
    dev.getSkills().size(); // Access lazy collection while session is open
    return dev;
}
```

**Fix 2: Fetch the data eagerly for this specific query using `@EntityGraph`**

```java
// In the repository:
@EntityGraph(attributePaths = {"skills"})
Optional<Developer> findById(Long id);
// Hibernate generates a JOIN query that fetches skills in one shot
```

**Fix 3: Use JOIN FETCH in JPQL**

```java
@Query("SELECT d FROM Developer d LEFT JOIN FETCH d.skills WHERE d.id = :id")
Optional<Developer> findByIdWithSkills(@Param("id") Long id);
```

---

## 8. The N+1 Query Problem

This is one of the most damaging performance problems in JPA applications.

**The scenario:**

```java
// You fetch all developers:
List<Developer> developers = developerRepository.findAll();
// SQL: SELECT * FROM developers  → 100 rows returned

// Then you iterate and access skills:
developers.forEach(d -> {
    System.out.println(d.getName() + ": " + d.getSkills()); // LAZY load each!
});
// SQL: SELECT * FROM developer_skills WHERE developer_id = 1
// SQL: SELECT * FROM developer_skills WHERE developer_id = 2
// SQL: SELECT * FROM developer_skills WHERE developer_id = 3
// ... 100 more SQL queries!

// Total: 1 + 100 = 101 queries. N+1 problem.
```

**Fix: JOIN FETCH in the query**

```java
@Query("SELECT DISTINCT d FROM Developer d LEFT JOIN FETCH d.skills")
List<Developer> findAllWithSkills();
// SQL: SELECT DISTINCT d.*, s.* FROM developers d
//      LEFT JOIN developer_skills ds ON d.id = ds.developer_id
//      LEFT JOIN skills s ON ds.skill_id = s.id
// Total: 1 query
```

---

## 9. Repository Updates

**`src/main/java/com/devconnect/repository/SkillRepository.java`**

```java
package com.devconnect.repository;

import com.devconnect.model.Skill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByNameIgnoreCase(String name);
    List<Skill> findByCategory(String category);
    boolean existsByNameIgnoreCase(String name);
}
```

**`src/main/java/com/devconnect/repository/ProjectRepository.java`**

```java
package com.devconnect.repository;

import com.devconnect.model.Developer;
import com.devconnect.model.Project;
import com.devconnect.model.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByOwner(Developer owner);
    List<Project> findByStatus(ProjectStatus status);
    long countByStatus(ProjectStatus status);

    @Query("SELECT p FROM Project p LEFT JOIN FETCH p.techStack WHERE p.status = :status")
    List<Project> findByStatusWithTechStack(@Param("status") ProjectStatus status);
}
```

**`src/main/java/com/devconnect/repository/ProjectMemberRepository.java`**

```java
package com.devconnect.repository;

import com.devconnect.model.Developer;
import com.devconnect.model.Project;
import com.devconnect.model.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {
    List<ProjectMember> findByProject(Project project);
    boolean existsByProjectAndDeveloper(Project project, Developer developer);
    long countByProject(Project project);
}
```

---

## 10. Updated DeveloperRepository

**`src/main/java/com/devconnect/repository/DeveloperRepository.java`** (updated)

```java
package com.devconnect.repository;

import com.devconnect.model.Developer;
import com.devconnect.model.Skill;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    Optional<Developer> findByEmailIgnoreCase(String email);

    List<Developer> findByNameContainingIgnoreCase(String name);

    // Fetch with skills eagerly for this specific query:
    @EntityGraph(attributePaths = {"skills"})
    Optional<Developer> findWithSkillsById(Long id);

    // Find developers who have a specific skill:
    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE s = :skill")
    List<Developer> findBySkillsContaining(@Param("skill") Skill skill);

    // Paginated version for use in Lecture 8:
    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE LOWER(s.name) = LOWER(:skillName)")
    Page<Developer> findBySkillName(@Param("skillName") String skillName, Pageable pageable);

    // JOIN FETCH to solve N+1 when loading all developers with skills:
    @Query("SELECT DISTINCT d FROM Developer d LEFT JOIN FETCH d.skills")
    List<Developer> findAllWithSkills();
}
```

---

## 11. Updated Service Layer

**`src/main/java/com/devconnect/service/impl/DeveloperServiceImpl.java`** (updated)

```java
@Override
public Developer createDeveloper(Developer developer) {
    if (developerRepository.findByEmailIgnoreCase(developer.getEmail()).isPresent()) {
        throw new RuntimeException("Email already registered: " + developer.getEmail());
    }
    return developerRepository.save(developer);
}

// New method: add existing skills to a developer
public Developer addSkillsToDeveloper(Long developerId, List<Long> skillIds) {
    Developer developer = developerRepository.findById(developerId)
        .orElseThrow(() -> new RuntimeException("Developer not found: " + developerId));

    List<Skill> skills = skillRepository.findAllById(skillIds);
    developer.getSkills().addAll(skills);
    return developerRepository.save(developer);
}
```

---

## 12. Common Mistakes

### Mistake 1: Forgetting `@JsonIgnore` on bidirectional relationships

```java
// Without @JsonIgnore on ownedProjects in Developer:
// GET /api/v1/developers/1 → Jackson serializes developer
// → serializes developer.ownedProjects
//   → serializes project.owner (which is the Developer!)
//     → serializes developer.ownedProjects again...
// Result: StackOverflowError / "Could not write JSON: Infinite recursion"

// FIX: @JsonIgnore on the back-reference side
@OneToMany(mappedBy = "owner", cascade = CascadeType.ALL)
@JsonIgnore
private List<Project> ownedProjects;
```

### Mistake 2: Wrong `mappedBy` value

```java
// mappedBy must reference the FIELD NAME in the other entity, not the column name

// Project entity has:
@ManyToOne
@JoinColumn(name = "owner_id")
private Developer owner;   // field name is "owner"

// Developer entity MUST say:
@OneToMany(mappedBy = "owner")  // correct — matches field name
// NOT:
@OneToMany(mappedBy = "owner_id")  // WRONG — that's the column name
```

### Mistake 3: `CascadeType.REMOVE` on `@ManyToMany`

```java
// DANGEROUS:
@ManyToMany(cascade = CascadeType.REMOVE)
private List<Skill> skills;

// When you delete a developer:
// → Hibernate deletes the developer_skills join records (good)
// → Hibernate also deletes all Skill entities! (BAD)
// → "Java" skill is deleted even though other developers need it

// CORRECT: no cascade on many-to-many, or only PERSIST/MERGE:
@ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
private List<Skill> skills;
```

### Mistake 4: Accessing LAZY collections outside transaction

Already covered in section 7. Always ensure lazy collection access happens within a `@Transactional` method or use `@EntityGraph` / `JOIN FETCH`.

---

## 13. Database Tables Created by Hibernate

```sql
-- developers table (already existed)
ALTER TABLE developers DROP COLUMN skills; -- removing old ElementCollection

-- skills table (new)
CREATE TABLE skills (
    id       BIGSERIAL PRIMARY KEY,
    name     VARCHAR(100) NOT NULL UNIQUE,
    category VARCHAR(50)
);

-- developer_skills join table (new, replaces old ElementCollection)
CREATE TABLE developer_skills (
    developer_id BIGINT NOT NULL REFERENCES developers(id),
    skill_id     BIGINT NOT NULL REFERENCES skills(id),
    PRIMARY KEY (developer_id, skill_id)
);

-- projects table (updated)
CREATE TABLE projects (
    id          BIGSERIAL PRIMARY KEY,
    title       VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    status      VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    owner_id    BIGINT NOT NULL REFERENCES developers(id),
    created_at  TIMESTAMP
);

-- project_tech_stack join table
CREATE TABLE project_tech_stack (
    project_id BIGINT REFERENCES projects(id),
    skill_id   BIGINT REFERENCES skills(id),
    PRIMARY KEY (project_id, skill_id)
);

-- project_members table
CREATE TABLE project_members (
    id           BIGSERIAL PRIMARY KEY,
    project_id   BIGINT REFERENCES projects(id),
    developer_id BIGINT REFERENCES developers(id),
    role         VARCHAR(20) DEFAULT 'CONTRIBUTOR',
    joined_at    TIMESTAMP,
    UNIQUE (project_id, developer_id)
);
```

---

## 📝 Assignment — Feature Tickets

### Required
**TICKET-014:** Create the `Skill` entity and `SkillRepository`. Add `POST /api/v1/skills` (create) and `GET /api/v1/skills` (list all) endpoints.

**TICKET-015:** Update `DeveloperServiceImpl` to accept a `List<Long> skillIds` when creating a developer, and properly link existing `Skill` entities (using `skillRepository.findAllById()`).

**TICKET-016:** Create `ProjectMember` entity and `ProjectMemberRepository`. Add an endpoint `GET /api/v1/projects/{id}/members` that returns all members of a project.

### Stretch Goal
**TICKET-017:** Use `@Query` with `JOIN FETCH` to solve the N+1 problem in `getAllDevelopers()`. Enable `show-sql=true` and verify that fetching 10 developers generates 1 query (with JOIN FETCH) instead of 11 queries (without it).

---

## 📚 Definitions Summary

| Term | Definition |
|------|-----------|
| **ER Diagram** | Entity-Relationship diagram — visual model of entities and their relationships |
| **`@OneToMany`** | One parent entity → many child entities |
| **`@ManyToOne`** | Many child entities → one parent entity (owns the FK column) |
| **`@ManyToMany`** | Many entities ↔ many entities, managed via a join table |
| **`@JoinColumn`** | Specifies the foreign key column name |
| **`@JoinTable`** | Specifies the join table name and FK columns for `@ManyToMany` |
| **`mappedBy`** | Points to the field in the other entity that owns the foreign key |
| **Owning side** | The entity that holds the foreign key column (the `@ManyToOne` or `@JoinTable` side) |
| **Inverse side** | The entity that has `mappedBy` — does not own the FK column |
| **CascadeType** | Specifies which JPA operations should cascade from parent to children |
| **`FetchType.LAZY`** | Related data is loaded only when first accessed |
| **`FetchType.EAGER`** | Related data is always loaded with the parent |
| **LazyInitializationException** | Error when accessing a lazy collection outside a Hibernate session |
| **N+1 Problem** | Loading N parents generates N+1 queries (one for parents + one per child) |
| **JOIN FETCH** | JPQL clause that loads associations eagerly in a single query |
| **`@EntityGraph`** | Annotation to specify which associations to eagerly load for a specific query |
| **`@JsonIgnore`** | Tells Jackson to skip this field during serialization (prevents infinite recursion) |
