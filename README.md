# DevConnect API — Lab 01 (Group B)

**Group:** B  ·  **Starter:** `ayushsharmasst/DevConnectGroupB`
**Stack:** Spring Boot 4.1.2 · Java 17+ · Spring Data JPA (Hibernate) · PostgreSQL

The Developer and Project modules are complete from HTTP request to database and back.
Controllers accept and return only DTOs; entities never cross the API boundary.

---

## 1. Setup

### Database (PostgreSQL)
```sql
-- run in psql / pgAdmin as the postgres superuser
CREATE USER devconnect_b WITH PASSWORD 'choose_a_password';
CREATE DATABASE "devconnectB" OWNER devconnect_b;
```
Hibernate creates the tables on first start (`ddl-auto=update`), and data is kept across restarts.

### Credentials (never committed)
`application.properties` reads `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`.
Copy `local.properties.example` to `local.properties` (same folder as `pom.xml`) and fill it in.
`local.properties` is in `.gitignore`. Environment variables with the same names also work.

### Run
```bash
./mvnw spring-boot:run          # macOS / Linux
mvnw.cmd spring-boot:run        # Windows
```
Health check: `GET http://localhost:8080/health`

---

## 2. Endpoints

| Method | Path | Body | Success | Errors |
|---|---|---|---|---|
| POST | `/api/v1/developers` | CreateDeveloperRequestDTO | 201 | 400, 409 |
| GET | `/api/v1/developers` | – | 200 (list) | – |
| GET | `/api/v1/developers/{id}` | – | 200 | 404 |
| PUT | `/api/v1/developers/{id}` | ReplaceDeveloperRequestDTO | 200 | 400, 404, 409 |
| PATCH | `/api/v1/developers/{id}` | PatchDeveloperRequestDTO | 200 | 400, 404, 409 |
| GET | `/api/v1/developers/search?skill=Java` | – | 200 (list) | 400 |
| POST | `/api/v1/projects` | CreateProjectRequestDTO | 201 | 400, 404, 409 |
| GET | `/api/v1/projects` | – | 200 (list) | – |
| GET | `/api/v1/projects/{id}` | – | 200 | 404 |
| PUT | `/api/v1/projects/{id}` | ReplaceProjectRequestDTO | 200 | 400, 404, 409 |
| PATCH | `/api/v1/projects/{id}` | PatchProjectRequestDTO | 200 | 400, 404, 409 |
| GET | `/api/v1/projects/search?skill=React` | – | 200 (list) | 400 |
| GET | `/api/v1/projects/developer/{developerId}` | – | 200 (list) | 404 |

* List and search endpoints return `200` with `[]` when nothing matches (consistent for every list).
* `404`: the id in the path, or an `ownerId` / member `developerId` in the body, does not exist.
* `409`: duplicate value (see rules below).
* `400`: a required field is missing or blank.
* Error bodies are Spring Boot's default error JSON, with the reason in `message`.

---

## 3. Request / response fields

### Developer

**CreateDeveloperRequestDTO** (POST)

| Field | Type | Required | Notes |
|---|---|---|---|
| name | string | yes | |
| email | string | yes | unique (case-insensitive) |
| phoneNumber | string | yes | unique |
| bio | string | yes | |
| city | string | no | |
| yearsOfExperience | number | no | 0–60 |
| gitHubUrl | string | no | unique if given |
| linkedInUrl | string | no | unique if given |
| skills | string[] | no | skill names, e.g. `["Java","Spring Boot"]` |

`id`, `createdAt` and `updatedAt` are never accepted; the server sets them.
Each skill name is looked up in the `skills` table (case-insensitive). If it does not exist it is
created with category `General`, then attached to the developer. Repeated names are de-duplicated.

**ReplaceDeveloperRequestDTO** (PUT): same fields as create. PUT replaces the whole editable state:
`name`, `email`, `phoneNumber` and `bio` are required, and an omitted optional field
(`city`, `yearsOfExperience`, `gitHubUrl`, `linkedInUrl`, `skills`) becomes `null` or empty.

**PatchDeveloperRequestDTO** (PATCH): same fields, all optional.

* An **omitted field or explicit `null` is left unchanged.** Plain Java DTOs cannot tell those two apart,
  so `null` is treated as "not sent".
* To **clear** an optional text field (`city`, `gitHubUrl`, `linkedInUrl`), send `""`.
* Required fields (`name`, `email`, `phoneNumber`, `bio`) cannot be blanked: `""` gives 400.
* `skills`, if present, **replaces** the skill list; `[]` removes all skills.

**DeveloperResponseDTO**
`id, name, email, phoneNumber, bio, city, yearsOfExperience, gitHubUrl, linkedInUrl,
skills: [{id, name, category}], createdAt, updatedAt`.
Projects are not nested (use `/api/v1/projects/developer/{id}`), so there is no recursive JSON.

### Project

**CreateProjectRequestDTO** (POST)

| Field | Type | Required | Notes |
|---|---|---|---|
| title | string | yes | unique per owner (case-insensitive) |
| description | string | yes | |
| status | enum | no | `OPEN` (default), `IN_PROGRESS`, `COMPLETED`, `CANCELLED` |
| ownerId | number | yes | must be an existing developer |
| members | array | no | `[{ "developerId": 2, "role": "CONTRIBUTOR" }]`; role ∈ `OWNER, ADMIN, MENTOR, CONTRIBUTOR` (default `CONTRIBUTOR`) |

**ReplaceProjectRequestDTO** (PUT): `title`, `description`, `status` and `ownerId` are all required.
`members` replaces the member list; omitted means no members.

**PatchProjectRequestDTO** (PATCH): all optional; `null` or omitted means unchanged; `title` and
`description` cannot be blanked. `members`, if present, replaces the member list (`[]` removes all).

When members are replaced, developers who stay keep their row and `joinedAt` and only the role is
updated; removed members are deleted, and new ones are inserted.

**ProjectResponseDTO**
`id, title, description, status, owner: {id, name, email},
members: [{developerId, developerName, role, joinedAt}], createdAt, updatedAt`.

---

## 4. Business rules

| Rule | Result |
|---|---|
| Developer email, phone, LinkedIn or GitHub already used by another developer | 409 |
| Same owner already has a project with this title | 409 |
| Same developer listed twice in `members` (mirrors the `(project_id, developer_id)` unique constraint) | 409 |
| `ownerId` or member `developerId` not found | 404 |
| On updates, `id`, `createdAt` and member `joinedAt` are preserved; `updatedAt` is refreshed by `@PreUpdate` | – |

---

## 5. Design notes

* **Layers:** Controller (HTTP only) → Service (validation, rules, mapping, `@Transactional`) →
  Repository (entities only). Mapping lives in `mapper/DeveloperMapper` and `mapper/ProjectMapper`,
  which only the services use.
* **Errors:** the service throws `ResourceNotFoundException` / `ConflictException` / `BadRequestException`,
  which carry `@ResponseStatus`. There is no global exception handler, since that is out of scope.
* **`spring.jpa.open-in-view=false`:** all lazy collections are read inside service transactions.
* **Queries**
  * Standard CRUD uses `JpaRepository` (`save`, `findById`, `findAll`, `existsById`, `delete`).
  * Duplicate checks use derived `existsBy...` / `existsBy...AndDeveloperIdNot` methods.
  * `SkillRepository.findByNameIgnoreCase` resolves skills.
  * **Developer skill search:** JPQL `SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE LOWER(s.name) = LOWER(:skillName)`.
  * **Projects by developer:** JPQL over both relationships, `Project.owner` **and** `Project.members → ProjectMember.developer`,
    with `DISTINCT` so a project appears once even if the developer is both owner and member.
  * **Project skill search:** Group B's `Project` entity has no skill field, and the entity model was kept
    as given. So a project matches a skill when its **owner or any member** has that skill
    (`Project → owner/members → Developer.skills → Skill.name`), again with `DISTINCT`.

### Changes made to the starter
* `Project`: added getters/setters for `title`, `description` and `status`, plus read-only getters for
  `projectId`, `createdAt` and `updatedAt`. No fields or relationships changed.
* `DeveloperRepository`: fixed the broken skill JPQL (`LOWER(s)` → `LOWER(s.name)`) and replaced the
  invalid native `existsByEmailOrPhoneNumber` query with derived existence checks.
* `CreateDeveloperRequestDTO`: added `city` and `skills`; `yearsOfExperience` is now a `Double` to match the
  entity; replaced the empty phone `@Pattern` regex. These validation annotations are documentation only:
  `@Valid` is not used, because Bean Validation is out of scope.
* The DB password moved out of `application.properties` into the git-ignored `local.properties`.
* New: Project controller/service/repository, `SkillRepository`, `ProjectMemberRepository`, all DTOs,
  mappers and exceptions.

---

## 6. Verification checklist

Import `postman/DevConnect-GroupB.postman_collection.json` into Postman and run it top to bottom on an
**empty database** with the Collection Runner. It saves the created ids into collection variables and
has a test on every request.

- [ ] Create developer A and B (201), then retrieve by id (200)
- [ ] Duplicate email gives 409; unknown id gives 404
- [ ] List developers
- [ ] Skill search: `java` matches both; `Haskell` returns `[]`
- [ ] PATCH city/experience: name, email and skills unchanged
- [ ] PATCH email to another developer's gives 409
- [ ] PUT full replace (200); PUT missing name gives 400; PUT unknown id gives 404
- [ ] Create project with a member (201); duplicate title, unknown owner and duplicate member are rejected
- [ ] List, get by id, unknown id gives 404
- [ ] Projects by developer B (member) returns the project; unknown developer gives 404
- [ ] Project skill search: `React` (member's skill) matches; `Haskell` returns `[]`
- [ ] PATCH status only: title and members unchanged
- [ ] PUT project (members' roles replaced); PUT missing status gives 400
- [ ] **Restart the app**, then GET developers and projects again: the data is still there (PostgreSQL + `ddl-auto=update`)
- [ ] Response JSON contains only DTO fields: no `ownedProjects`, `enrolledProjects` or nested entity graphs

## 7. Incomplete work / known limits
* Bean Validation, global exception handling, authentication and pagination are out of scope for this lab and not implemented.
* PATCH cannot distinguish an explicit `null` from an omitted field; both mean "unchanged" (see §3).
* There is no Skill CRUD endpoint (not required); skills are created through developer requests.
