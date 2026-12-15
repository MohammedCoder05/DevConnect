# DevConnect Backend (Spring Boot)

Developer Collaboration Platform REST API built with Spring Boot, Spring Data JPA, Bean Validation, and PostgreSQL.

**Author / Group:** Mohammed *(add teammate names/IDs here if submitting as a group)*  
**Repository:** https://github.com/MohammedCoder05/DevConnect

---

## Tech Stack

- **Java:** 17 (compiled with `--release 17`)
- **Framework:** Spring Boot 3.2.0 (`spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **Database:** PostgreSQL 17 (runtime) / H2 in PostgreSQL compatibility mode (automated tests)
- **Build Tool:** Maven Wrapper (`./mvnw`)

---

## Setup & Database Instructions

### 1. Create PostgreSQL Database & User

Start PostgreSQL on `localhost:5432` and run:

```sql
CREATE USER devconnect_user WITH PASSWORD 'devconnect_pass';
CREATE DATABASE devconnect OWNER devconnect_user;
GRANT ALL PRIVILEGES ON DATABASE devconnect TO devconnect_user;
```

Or via Docker:

```bash
docker run --name devconnect-db \
  -e POSTGRES_DB=devconnect \
  -e POSTGRES_USER=devconnect_user \
  -e POSTGRES_PASSWORD=devconnect_pass \
  -p 5432:5432 \
  -d postgres:15-alpine
```

Default configuration in `src/main/resources/application.properties`:
- `spring.datasource.url=jdbc:postgresql://localhost:5432/devconnect`
- `spring.datasource.username=devconnect_user`
- `spring.datasource.password=devconnect_pass`
- `spring.jpa.hibernate.ddl-auto=update`

### 2. Run the Application

```bash
./mvnw spring-boot:run
```

Server starts on `http://localhost:8080`.

### 3. Run Automated Tests

```bash
./mvnw test
```

Tests run against an isolated in-memory H2 database configured in PostgreSQL mode (`src/test/resources/application.properties`).

---

## API Endpoints

### Health & Metrics
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `GET` | `/health` | Basic liveness check | `200` |
| `GET` | `/api/v1/status` | Service name, status, version, timestamp | `200` |
| `GET` | `/api/v1/ping?name=` | Ping greeting | `200` |
| `GET` | `/api/v1/metrics` | Developer service call counter | `200` |

### Skills (`/api/v1/skills`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/skills` | Create a skill | `201`, `400`, `409` |
| `GET` | `/api/v1/skills` | List all skills | `200` |
| `DELETE` | `/api/v1/skills/{id}` | Delete a skill | `204`, `404` |

### Developers (`/api/v1/developers`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create developer profile | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/developers` | List all developers (`?sort=name&order=asc\|desc`) | `200` |
| `GET` | `/api/v1/developers/{id}` | Retrieve developer by ID | `200`, `404` |
| `PUT` | `/api/v1/developers/{id}` | Full update of developer profile | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer profile | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/v1/developers/{id}` | Delete developer profile | `204`, `404` |
| `GET` | `/api/v1/developers/search` | Search by `?skill=` or `?name=` | `200` |
| `GET` | `/api/v1/developers/{id}/projects` | List projects owned/joined by developer | `200`, `404` |
| `POST` | `/api/v1/developers/{id}/skills` | Add skill IDs to developer | `200`, `400`, `404` |

### Projects (`/api/v1/projects`)
| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create project (auto-adds owner as `OWNER`/`ACTIVE`) | `201`, `400`, `404` |
| `GET` | `/api/v1/projects` | List all projects | `200` |
| `GET` | `/api/v1/projects/{id}` | Retrieve project by ID | `200`, `404` |
| `PUT` | `/api/v1/projects/{id}` | Full update of project | `200`, `400`, `404` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200`, `400`, `404` |
| `DELETE` | `/api/v1/projects/{id}` | Delete project | `204`, `404` |
| `GET` | `/api/v1/projects/search?skill=` | Search projects by required skill | `200` |
| `GET` | `/api/v1/projects/developer/{developerId}` | List projects by developer ID | `200`, `404` |
| `GET` | `/api/v1/projects/{id}/members` | List project members | `200`, `404` |
| `POST` | `/api/v1/projects/{projectId}/apply` | Apply to join a project (`PENDING` contributor) | `201`, `400`, `404`, `409` |

---

## DTO Contracts & PUT vs. PATCH Semantics

Persistence entities (`Developer`, `Project`, `Skill`, `ProjectMember`) are never accepted or returned directly by controllers.

### Full Update (`PUT`) vs. Partial Update (`PATCH`)
- **`PUT`** (`UpdateDeveloperRequest`, `UpdateProjectRequest`): Full replacement of user-editable fields. Required fields (`name`, `email`, `yearsOfExperience` for Developer; `title`, `description`, `status`, `requiredSkillIds` for Project) must be supplied. Optional fields (`bio`, `githubUsername`, `linkedinUrl`, `maxTeamSize`, `deadline`, `repositoryUrl`, and Developer `skillIds`) replace existing values—omitting them or passing `null` clears them. Server-managed fields (`id`, `createdAt`, `owner`, `members`) are always preserved.
- **`PATCH`** (`PatchDeveloperRequest`, `PatchProjectRequest`): Partial update. All fields are optional. **Explicit `null` handling:** Both omitted JSON fields and explicit `null` values deserialize to `null` and leave the existing database value unchanged. Only non-null fields are validated and applied.

### Request & Response Field Summary

#### `CreateDeveloperRequest` / `UpdateDeveloperRequest` / `PatchDeveloperRequest`
- `name` (`String`, 2–100 chars, required on POST/PUT)
- `email` (`String`, valid email, unique, required on POST/PUT)
- `bio` (`String`, max 2000 chars, no HTML `<` or `>`, optional)
- `yearsOfExperience` (`Integer`, 0–60, required on POST/PUT)
- `githubUsername` (`String`, 1–39 alphanumeric/single-hyphen chars, optional)
- `linkedinUrl` (`String`, max 255 chars, optional)
- `skillIds` (`List<Long>`, max 10 IDs, optional)

#### `DeveloperResponse`
- `id`, `name`, `email`, `bio`, `yearsOfExperience`, `githubUsername`, `linkedinUrl`
- `skills`: `List<String>` (sorted skill names)
- `activeProjectCount`: `int` (computed count of `ACTIVE` memberships)
- `createdAt`, `updatedAt` (server-managed timestamps)

#### `CreateProjectRequest` / `UpdateProjectRequest` / `PatchProjectRequest`
- `title` (`String`, 3–200 chars, required on POST/PUT)
- `description` (`String`, 20–5000 chars, no HTML `<` or `>`, required on POST/PUT)
- `ownerDeveloperId` (`Long`, positive, required on POST; immutable on PUT/PATCH)
- `status` (`ProjectStatus`: `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`; defaults to `OPEN` on POST, required on PUT)
- `maxTeamSize` (`Integer`, positive, optional)
- `deadline` (`LocalDate`, future date, optional)
- `repositoryUrl` (`String`, max 500 chars, optional)
- `requiredSkillIds` (`List<Long>`, positive IDs, required on POST/PUT)

#### `ProjectResponse`
- `id`, `title`, `description`, `maxTeamSize`, `currentMemberCount`, `deadline`, `repositoryUrl`, `status`, `createdAt`, `updatedAt`
- `ownerSummary`: `DeveloperSummaryResponse` (`id`, `name`)
- `requiredSkills`: `List<String>` (sorted skill names)
- `members`: `List<MemberSummary>` (`developerSummary`, `role`, `status`)

---

## Verification Performed

1. **Automated Test Suite (`./mvnw test`)**:
   - **12 tests run, 0 failures, 0 errors, 0 skipped** across `JpaRepositoryTests`, `HealthControllerTest`, `ProjectAndSkillControllerTest`, `DeveloperControllerTest`, `DeveloperServiceImplTest`, and `DevconnectApplicationTests`.
   - Verified CRUD, PUT full replacement, PATCH partial updates, skill-based searches (matching and empty non-matching), projects-by-developer queries, duplicate conflicts (`409`), unknown IDs (`404`), and DTO validation (`400`).
2. **Live PostgreSQL 17 End-to-End & Restart Persistence Check**:
   - Started `devconnect-0.0.1-SNAPSHOT.jar` against PostgreSQL 17 (`localhost:5432/devconnect`).
   - Created skills, created/retrieved/PATCHed/PUT/searched developer and project records, tested `409 Conflict` (duplicate email) and `404 Not Found` (unknown IDs), queried `/api/v1/developers/1/projects`.
   - Stopped and restarted the Spring Boot process, then verified `GET /api/v1/developers/1` and `GET /api/v1/projects/1` returned all persisted data from PostgreSQL intact.
3. **Postman Collection**:
   - Included in [`postman/DevConnect_Lab01.postman_collection.json`](postman/DevConnect_Lab01.postman_collection.json).

---

## Known Limitations / Out of Scope for Lab 01

- **Global `@RestControllerAdvice`:** Not included in Lab 01 scope; `404`/`409`/`400` business errors use `@ResponseStatus` custom exceptions (`ResourceNotFoundException`, `DuplicateResourceException`, `BadRequestException`) and Spring's default `MethodArgumentNotValidException` handling.
- **Authentication & Authorization:** Not yet implemented (planned for later modules).
- **Pagination:** List and search endpoints currently return unpaginated lists.
- **Application Approval Workflow:** `POST /api/v1/projects/{projectId}/apply` creates a `PENDING` `ProjectMember` record in PostgreSQL; separate approve/reject endpoints are left for future modules.
