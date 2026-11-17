# React 1:1 API contract
The attached frontend calls `/auth`, `/student`, `/roadmap`, `/learning`, `/interview`, `/placement`, `/recruiter`, `/notification`, and `/admin`. Gateway compatibility routes preserve those prefixes. `frontend-services-original.js` is included as the exact uploaded contract.

The generated services use full layered packages: controller, dto/request, dto/response, entity, mapper, repository, service, service/impl, exception, Flyway migration and tests. Provider-backed AI, payment, OTP, video, email/SMS, and cloud object storage still require credentials and provider-specific adapters.

## Project completion contract

All routes are under `/api/project/students/{studentId}` and require `roadmapKey` as a query parameter.

- `GET /projects` — canonical project list and status.
- `GET /projects/{nodeKey}/workspace` — overview, milestones, saved notes, setup state, evidence, and criteria-level review.
- `POST /projects/{nodeKey}/start` — creates/resumes the saved workspace and moves the project to `BUILDING`.
- `PUT /projects/{nodeKey}/workspace` — saves setup result, completed milestone keys, notes, and the last visited task.
- `POST /projects/{nodeKey}/submissions` — stores versioned evidence, validates URL formats, runs the declared evidence checks, and returns `CHANGES_REQUESTED` or `COMPLETE`.

Project state model: `NOT_STARTED -> BUILDING -> SUBMITTED -> CHANGES_REQUESTED -> COMPLETE`. Project milestone checks are self-reported progress and cannot directly produce `COMPLETE`.

## Role- and project-linked interview contract

`POST /api/interviews/start` accepts the existing role fields plus optional `projectId`, `projectTitle`, and `projectEvidenceSummary`. When present, the interview service instructs the AI to ground questions and feedback in only that declared evidence and not invent project details.

Interview responses now also return `roundType`, `difficulty`, `projectTitle`, and `startedAt`. These additive fields let the student experience label practice history and recommend the lowest-scoring round without changing existing request fields or routes.
