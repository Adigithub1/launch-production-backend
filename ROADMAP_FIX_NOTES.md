# LAUNCH roadmap backend correction

## What changed

- The selected `targetRole` is now the authoritative roadmap destination. Degree, discipline, branch and specialisation are context or fallbacks only.
- The summary roadmap now uses the same multidisciplinary `CareerCatalogService` as the graph roadmap.
- Every generated summary roadmap has six stages:
  1. Career Foundations
  2. Core Competencies
  3. Advanced & Specialized Skills
  4. Applied Practice & Assessment
  5. Projects & Portfolio
  6. Career Preparation
- `currentSkills`, `missingSkills`, career-specific projects and `roadmapKey` are persisted and returned by the API.
- Skill-gap matching is conservative: a broad skill such as `Java` does not incorrectly satisfy `Java and Spring Boot`.
- Regeneration preserves progress only for compatible phases (at least 60% topic overlap in the same stage/title); unrelated progress is not transferred when the career changes.
- The generation request explicitly accepts the complete profile context already sent by React: education level, discipline, degree, branch, specialisation, learning goal, stack, current skills, interests, preferences, focus and experience.
- Full-stack roadmaps honour Java, Node.js or Python stack selection.
- Added `V3__personalized_roadmap_evidence.sql` for persisted roadmap evidence.

## Main files

- `roadmap-service/src/main/java/com/launch/roadmapservice/service/PersonalizedRoadmapPlanner.java`
- `roadmap-service/src/main/java/com/launch/roadmapservice/service/impl/RoadmapServiceImpl.java`
- `roadmap-service/src/main/java/com/launch/roadmapservice/entity/Roadmap.java`
- `roadmap-service/src/main/java/com/launch/roadmapservice/dto/request/GenerateRoadmapRequest.java`
- `roadmap-service/src/main/resources/db/migration/V3__personalized_roadmap_evidence.sql`
- `roadmap-service/src/test/java/com/launch/roadmapservice/service/PersonalizedRoadmapPlannerTest.java`

## Validation completed

- All roadmap-service main Java sources compiled with Java 17.
- Focused planner smoke checks passed for career-over-branch selection, six stages, skill-gap filtering, projects, compound-skill safety and full-stack technology selection.
- Frontend request-contract deserialization passed for all profile fields.
- The bundled `roadmap-service` JAR was refreshed with the corrected classes and migration.

Maven was not installed in the correction environment, so the full Maven/JUnit suite was not run. Run `mvn test` inside `roadmap-service` before deployment.

## Database

The supplied local configuration uses `spring.jpa.hibernate.ddl-auto: update`, so the new collection tables can be created by Hibernate. For controlled environments, enable Flyway in your deployment configuration and apply `V3__personalized_roadmap_evidence.sql`.

## Security before deployment

The original archive contains credentials and secrets in configuration files. They were not changed as part of this focused roadmap correction. Rotate them and replace literal values with environment variables before production deployment.
