# DevConnect API — Lab 01 (Group B)

Spring Boot REST API for connecting **Developers** and **Projects**, built for the **DevConnect API – Lab 01** assignment (**Group B**).

---

## Technologies Used

- **Java 17** (compiled with target `17`; verified running on OpenJDK 21)
- **Spring Boot 4.1.2** (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **Hibernate ORM / Spring Data JPA**
- **PostgreSQL** (primary database configured in `application.properties`)
- **H2 Database** (used for automated integration tests and the optional `local` file-based persistence profile)
- **Maven** via Maven Wrapper (`mvnw` / `mvnw.cmd`)

---

## Project Structure

```text
DevConnectGroupB/
├── DevConnectGroupB.postman_collection.json
├── README.md
├── pom.xml
├── mvnw / mvnw.cmd
└── src/
    ├── main/
    │   ├── java/com/devconnect/DevConnect/
    │   │   ├── DevConnectApplication.java
    │   │   ├── controller/
    │   │   │   ├── DeveloperController.java
    │   │   │   ├── HealthController.java
    │   │   │   └── ProjectController.java
    │   │   ├── dto/
    │   │   │   ├── developer/
    │   │   │   │   ├── CreateDeveloperRequestDTO.java
    │   │   │   │   ├── DeveloperResponseDTO.java
    │   │   │   │   ├── PatchDeveloperRequestDTO.java
    │   │   │   │   └── UpdateDeveloperRequestDTO.java
    │   │   │   └── project/
    │   │   │       ├── CreateProjectRequestDTO.java
    │   │   │       ├── PatchProjectRequestDTO.java
    │   │   │       ├── ProjectMemberRequestDTO.java
    │   │   │       ├── ProjectMemberResponseDTO.java
    │   │   │       ├── ProjectResponseDTO.java
    │   │   │       └── UpdateProjectRequestDTO.java
    │   │   ├── exception/
    │   │   │   ├── ConflictException.java
    │   │   │   ├── GlobalExceptionHandler.java
    │   │   │   └── ResourceNotFoundException.java
    │   │   ├── model/
    │   │   │   ├── Developer.java
    │   │   │   ├── MemberRole.java
    │   │   │   ├── Project.java
    │   │   │   ├── ProjectMember.java
    │   │   │   ├── ProjectStatus.java
    │   │   │   └── Skill.java
    │   │   ├── repository/
    │   │   │   ├── DeveloperRepository.java
    │   │   │   ├── ProjectRepository.java
    │   │   │   └── SkillRepository.java
    │   │   └── service/
    │   │       ├── DeveloperService.java
    │   │       ├── ProjectService.java
    │   │       └── Impl/
    │   │           ├── DeveloperServiceImpl.java
    │   │           └── ProjectServiceImpl.java
    │   └── resources/
    │       ├── application.properties
    │       └── application-local.properties
    └── test/
        ├── java/com/devconnect/DevConnect/
        │   ├── DevConnectApiIntegrationTests.java
        │   └── DevConnectApplicationTests.java
        └── resources/
            └── application.properties
```

---

## Prerequisites

- **JDK 17+** installed and available on `PATH`
- **PostgreSQL** (for the default PostgreSQL configuration), **or** use the built-in `local` profile for disk-persisted local execution without an external PostgreSQL server

---

## Database Configuration

No database credentials are hardcoded or committed in `application.properties`.

### Option 1: PostgreSQL (Default Profile)

`src/main/resources/application.properties` reads connection settings from environment variables with defaults for URL and username:

| Variable | Default | Description |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | HTTP server port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/devconnectB` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `devconnect_b` | PostgreSQL username |
| `DB_PASSWORD` | *(empty)* | PostgreSQL password (set in environment) |

Example setup in PowerShell before running:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/devconnectB"
$env:DB_USERNAME="devconnect_b"
$env:DB_PASSWORD="your_postgres_password"
.\mvnw.cmd spring-boot:run
```

Example setup in Linux/macOS:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/devconnectB
export DB_USERNAME=devconnect_b
export DB_PASSWORD=your_postgres_password
./mvnw spring-boot:run
```

### Option 2: Local Persistent File-Based Profile (`local`)

If PostgreSQL is not installed locally, `src/main/resources/application-local.properties` runs H2 in **PostgreSQL compatibility mode** backed by a persistent file at `./data/devconnect.mv.db` (`WRITE_DELAY=0`), so data survives application restarts:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Or using the packaged JAR:

```powershell
.\mvnw.cmd package -DskipTests
java -jar target\DevConnect-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

---

## API Endpoints

### Health Endpoints

| Method | Path | Description | Status |
| --- | --- | --- | --- |
| `GET` | `/health` | Basic liveness check | `200 OK` |
| `GET` | `/api/v1/status` | Service metadata and timestamp | `200 OK` |

### Developer Module (`/api/v1/developers`)

| Method | Path | Description | Status Codes |
| --- | --- | --- | --- |
| `POST` | `/api/v1/developers` | Create a new developer | `201`, `400`, `409` |
| `GET` | `/api/v1/developers` | Retrieve all developers (`List<DeveloperResponseDTO>`) | `200` |
| `GET` | `/api/v1/developers/{id}` | Retrieve a developer by ID | `200`, `404` |
| `PUT` | `/api/v1/developers/{id}` | Full update/replacement of a developer | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of a developer | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Case-insensitive skill-based developer search | `200` |

### Project Module (`/api/v1/projects`)

| Method | Path | Description | Status Codes |
| --- | --- | --- | --- |
| `POST` | `/api/v1/projects` | Create a new project | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects` | Retrieve all projects (`List<ProjectResponseDTO>`) | `200` |
| `GET` | `/api/v1/projects/{id}` | Retrieve a project by ID | `200`, `404` |
| `PUT` | `/api/v1/projects/{id}` | Full update/replacement of a project | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of a project | `200`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Case-insensitive skill-based project search | `200` |
| `GET` | `/api/v1/projects/developer/{developerId}` | Retrieve projects owned by or joined by a developer | `200`, `404` |

> **Note on Project Skill Search:** In Group B's entity schema, `Project` links to `Developer` via `owner` and `members` (`ProjectMember.developer`), and `Developer` links to `Skill`. `GET /api/v1/projects/search?skill=...` therefore queries `DISTINCT` projects where either the project `owner` or any project `member`'s `developer` possesses the requested skill.

---

## DTO Reference

### Developer Request DTOs

#### `CreateDeveloperRequestDTO` (`POST`) & `UpdateDeveloperRequestDTO` (`PUT`)

| Field | Type | Required | Notes / Validation |
| --- | --- | --- | --- |
| `name` | `String` | Yes | Not blank, 2–100 chars |
| `email` | `String` | Yes | Valid email format, unique across developers |
| `phoneNumber` | `String` | Yes | 7–20 chars (`+`, digits, spaces, hyphens), unique across developers |
| `bio` | `String` | Yes | Not blank, max 2000 chars |
| `city` | `String` | No | Max 100 chars |
| `yearsOfExperience` | `Double` | Yes | `0` to `60` |
| `gitHubUrl` | `String` | No | GitHub username or `https://github.com/<username>`, unique when present |
| `linkedInUrl` | `String` | No | Max 255 chars, unique when present |
| `skills` | `List<String>` | No | Skill names (case-insensitively matched or created in `skills`) |

#### `PatchDeveloperRequestDTO` (`PATCH`)

Same fields as above, all **optional**. Non-null values are validated and applied; omitted or explicit `null` values leave existing fields untouched.

### Developer Response DTO (`DeveloperResponseDTO`)

Returned directly for single-record endpoints and as `List<DeveloperResponseDTO>` for list/search endpoints:

| Field | Type | Description |
| --- | --- | --- |
| `id` | `Long` | Server-generated developer ID |
| `name` | `String` | Developer name |
| `email` | `String` | Email address |
| `phoneNumber` | `String` | Phone number |
| `bio` | `String` | Developer bio |
| `city` | `String` | City (nullable) |
| `yearsOfExperience` | `Double` | Years of experience |
| `githubUrl` | `String` | GitHub username/URL (nullable) |
| `linkedinUrl` | `String` | LinkedIn URL (nullable) |
| `skills` | `List<String>` | Sorted list of skill names |
| `createdAt` | `LocalDateTime` | Server-managed creation timestamp (preserved across updates) |
| `updatedAt` | `LocalDateTime` | Server-managed last-update timestamp |

### Project Request DTOs

#### `CreateProjectRequestDTO` (`POST`)

| Field | Type | Required | Notes / Validation |
| --- | --- | --- | --- |
| `title` | `String` | Yes | Not blank, 2–150 chars; unique per `ownerId` (case-insensitive) |
| `description` | `String` | Yes | Not blank, max 2000 chars |
| `status` | `ProjectStatus` | No | `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED` (defaults to `OPEN` on `POST`) |
| `ownerId` | `Long` | Yes | Must reference an existing `Developer` (`404` if missing) |
| `members` | `List<ProjectMemberRequestDTO>` | No | Objects with `developerId` (required) and `memberRole` (`OWNER`, `ADMIN`, `MENTOR`, `CONTRIBUTOR`; defaults to `CONTRIBUTOR`) |

#### `UpdateProjectRequestDTO` (`PUT`)

Same fields as `CreateProjectRequestDTO`, except `status` is required (`@NotNull`), and `members` replaces the existing member list (empty/null clears members).

#### `PatchProjectRequestDTO` (`PATCH`)

All fields optional (`title`, `description`, `status`, `ownerId`, `members`).

### Project Response DTO (`ProjectResponseDTO`)

Returned directly for single-record endpoints and as `List<ProjectResponseDTO>` for list/search/by-developer endpoints:

| Field | Type | Description |
| --- | --- | --- |
| `id` | `Long` | Server-generated project ID |
| `title` | `String` | Project title |
| `description` | `String` | Project description |
| `status` | `ProjectStatus` | Project status enum |
| `ownerId` | `Long` | Owner developer ID |
| `ownerName` | `String` | Owner developer name |
| `members` | `List<ProjectMemberResponseDTO>` | Bounded member summaries (`developerId`, `developerName`, `memberRole`, `joinedAt`) |
| `createdAt` | `LocalDateTime` | Server-managed creation timestamp (preserved across updates) |
| `updatedAt` | `LocalDateTime` | Server-managed last-update timestamp |

---

## PATCH Behavior & Null Handling

Both `PATCH /api/v1/developers/{id}` and `PATCH /api/v1/projects/{id}` follow partial-update semantics:

- Only fields provided with non-null values in the JSON request body are updated.
- Fields that are **omitted** or explicitly set to **`null`** in the JSON body are treated as unchanged and keep their existing database values.
- `id` and `createdAt` are server-controlled and never overwritten by `PUT` or `PATCH`.
- Uniqueness constraints (`email`, `phoneNumber`, `gitHubUrl`, `linkedInUrl` on Developer; `(ownerId, title)` and duplicate member `developerId`s on Project) are still enforced with `409 Conflict`.

---

## Testing & Verification

### Automated Integration Tests

Run the test suite with:

```powershell
.\mvnw.cmd test
```

`DevConnectApiIntegrationTests` executes end-to-end HTTP + JPA tests covering:
- Developer: create (`201`), get by ID (`200`), list (`200`), `PUT` replace preserving `id`/`createdAt`, `PATCH` preserving omitted and explicit `null` fields, skill search match & non-match, unknown ID (`404`), and duplicate email conflict (`409`).
- Project: create (`201`), get by ID (`200`), list (`200`), `PUT` replace preserving `id`/`createdAt`, `PATCH` preserving omitted and explicit `null` fields, skill search via owner and member skills & non-match, unknown ID (`404`), duplicate `(ownerId, title)` conflict (`409`), duplicate member conflict (`409`), projects by developer ID (`200` for owner, member, and empty list for idle developer), and unknown developer ID (`404`).

### Live Restart Persistence Verification

Verified against the packaged JAR (`--spring.profiles.active=local` writing to `./data/devconnect.mv.db`):
- Created a developer and project via HTTP `POST` in process 1.
- Stopped process 1 and started process 2 against the same database file.
- Verified `GET /api/v1/developers/1`, `GET /api/v1/projects/1`, `GET /api/v1/projects/developer/1`, and `GET /api/v1/projects/search?skill=java` all returned the persisted data after restart.

---

## Postman Collection

Import `DevConnectGroupB.postman_collection.json` into Postman. It defines collection variables:
- `baseUrl` (`http://localhost:8080`)
- `developerId` (auto-populated by the "Create Developer (Owner)" test script)
- `memberDeveloperId` (auto-populated by the "Create Developer (Member)" test script)
- `projectId` (auto-populated by the "Create Project" test script)

All required endpoints (create, get all, get by ID, PUT, PATCH, skill search match/non-match, projects by developer ID, 404 cases, and 409 conflict cases) are included.
