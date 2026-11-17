# LAUNCH App Review Implementation Summary

## Outcome

The uploaded LAUNCH frontend and backend were updated against the full App Review and AI Simulator backlog while preserving the existing LAUNCH branding, theme system, and separate Learning, Projects, Interviews, Jobs, Applications, and Offers routes.

## Implemented report findings

### F01 — one progress truth

- Added `src/utils/journeyMetrics.js` with one named 11-field profile formula matching `StudentProfileMapper`.
- Dashboard recomputes the same profile metric instead of trusting a stale percentage.
- Profile checklist now uses the same fixed denominator and labels (`Degree category`, `Role designation`, etc.).
- Dashboard topic/project values continue to use actual API collection lengths and explicitly name the unit.

### F02 — one roadmap experience

- `/student/roadmap` remains the canonical five-phase roadmap.
- `/student/roadmap-graph` is now a compatibility redirect to the canonical route.
- `Continue roadmap` opens the next saved Learning topic from the canonical roadmap instead of a competing phase model.
- Replaced backend-style empty copy with a student-facing recovery action.

### F03, F05, F08, F09 and F11 — complete project loop

- Added a project overview before start: problem, audience, stack, prerequisites, device/connectivity requirements, effort, deliverables, and privacy notice.
- Added a resumable backend workspace with five milestones, 20–60 minute sessions, acceptance criteria, linked lessons, progressive hints, saved notes, setup result, and last visited task.
- Added targeted debugging for common command/path, connection, and syntax errors with a secret-removal warning.
- Added evidence submission fields for repository/private alternative, commit, demo, README, tests, explanation, AI-use disclosure, and secret check.
- Added versioned declared-rule review. Invalid URLs fail clearly. Criteria return individual pass/fail feedback. A submission reaches `COMPLETE` only when all seven checks pass; otherwise it reaches `CHANGES_REQUESTED` and can be resubmitted.
- Milestone checkboxes only record progress and cannot directly mark a project complete.
- Added V2 project-workspace database migration and validator tests.

### F04 — dashboard next action

- Added prerequisite-aware next-action selection: incomplete profile → resume saved learning → address active/changes-requested project → start prerequisite learning → start project → project interview.
- The selected action is promoted to the first dashboard hero slide with an explanation.

### F06 and F07 — copy and taxonomy

- Replaced “No current skills returned” with a student-facing Profile recovery action.
- Profile completion now uses “Degree category” and keeps role/branch controls separate from the metric.

### F10 — role- and project-linked interviews

- Added a dedicated interview experience that retains Aptitude, Domain, Managerial, and HR rounds.
- Completed projects can be selected as interview context.
- Interview start requests now carry optional project ID, title, and declared evidence summary.
- AI prompts explicitly require grounding in supplied evidence and prohibit invented project details.
- Added V2 interview migration and recent interview history on the page.

### Remaining career workflows

- Jobs are personalized to the saved target role and explain that match scores are not hiring decisions.
- Applying is explicit and creates a persistent application record; duplicate applications are prevented.
- Applications support stage filtering, next actions, interview preparation, and withdrawal.
- Offers no longer show sample data as real; the empty state explains when real offer records appear.
- These three student-side career screens use browser persistence because the uploaded placement backend only contained job CRUD. The storage API is isolated in `src/utils/careerStore.js` so it can be replaced by placement-service application/offer endpoints without changing screen behavior.

### Learning and saved progress

The uploaded Learning implementation already persisted course progress, notes, watched resources, last open topic, and resume navigation through the learning service. It was retained; dashboard and canonical-roadmap navigation now pass the same student/roadmap/topic identifiers into that existing flow.

### Security and privacy

- Removed hard-coded database, JWT, mail, and Razorpay secrets from Spring source configuration and replaced them with environment variables.
- Added `SECURITY_ENVIRONMENT.md` with required variables, rotation guidance, and V2 migration deployment notes.
- Project debug input remains local to the browser and is not submitted by the project API.

## Exact frontend file changes

### Added

- `src/pages/ProjectExperience.jsx`
- `src/pages/project-experience.css`
- `src/pages/InterviewExperience.jsx`
- `src/pages/CareerExperience.jsx`
- `src/utils/journeyMetrics.js`
- `src/utils/careerStore.js`
- `test/journeyMetrics.test.js`

### Modified

- `src/main.jsx` — routes new experiences; aliases old graph route to canonical roadmap.
- `src/api/projectApi.js` — fixes bearer-token header and adds workspace/start/save/submit methods.
- `src/pages/NetflixDashboard.jsx` — shared metric and prerequisite-aware next action.
- `src/pages/PremiumRoadmap.jsx` — canonical continuation and improved empty state.
- `src/pages/Student.jsx` — canonical profile checklist/percentage.
- `package.json` — adds `npm test`.

## Exact backend file changes

### Added — project-service

- `src/main/java/com/launch/projectservice/entity/ProjectWorkspace.java`
- `src/main/java/com/launch/projectservice/repository/ProjectWorkspaceRepository.java`
- `src/main/java/com/launch/projectservice/dto/request/ProjectExperienceDtos.java`
- `src/main/java/com/launch/projectservice/service/ProjectExperienceService.java`
- `src/main/java/com/launch/projectservice/service/ProjectEvidenceValidator.java`
- `src/main/resources/db/migration/V2__project_workspace_and_evidence.sql`
- `src/test/java/com/launch/projectservice/ProjectEvidenceValidatorTest.java`

### Modified — project-service

- `src/main/java/com/launch/projectservice/controller/ProjectRoadmapController.java` — adds workspace, start, save, and submission routes.
- `src/main/resources/application.yml` — environment-backed secrets.

### Added/modified — interview-service

- Added `src/main/resources/db/migration/V2__role_and_project_linked_interviews.sql`.
- Modified `StartInterviewRequest.java`, `InterviewSession.java`, `GeminiInterviewAIService.java`, and `InterviewService.java` for project grounding.
- Modified `application.yml` to use environment-backed secrets.

### Modified — shared backend configuration/documentation

- Added `SECURITY_ENVIRONMENT.md`.
- Expanded `API-CONTRACT.md` with project completion and interview contracts.
- Replaced hard-coded credentials in source `application.yml` files for admin, auth, billing, interview, learning, notification, project, roadmap, and student services.

## Verification performed

- Frontend: Node unit tests — **2 passed, 0 failed**.
- Frontend: Babel parser check — **61 source files parsed, 0 failures**.
- Backend: standalone Java compile/execution of project evidence validation — **passed** for complete and empty-evidence cases.
- Security scan: previously embedded database/JWT/mail/payment credential values no longer occur in source `application.yml` files.

## Verification limitation

A full Vite bundle and Maven service test run could not be completed in this container because the uploaded `node_modules` contains Windows-only Rollup binaries, Maven is not installed, and the environment blocks downloading the missing Linux/Maven packages with HTTP 403. This is an environment/toolchain limitation, not a claimed successful build. Run the commands below in the target development environment before deployment:

```bash
# frontend
rm -rf node_modules
npm ci
npm test
npm run build

# backend
mvn -f project-service/pom.xml test
mvn -f interview-service/pom.xml test
mvn -f student-service/pom.xml test
```

Back up PostgreSQL and apply the two V2 migrations through the normal deployment process before exercising the new endpoints.
