# LAUNCH backend environment requirements

Hard-coded credentials were removed from Spring configuration. Set these values through the deployment secret store or local shell before starting the affected services:

- `DB_PASSWORD` — PostgreSQL password.
- `JWT_SECRET` — base64-encoded signing key of production strength.
- `GCP_API_KEY` — Gemini API key for learning/interview AI features.
- `MAIL_PASSWORD` — mail-provider app password used by auth-service.
- `RAZORPAY_KEY_SECRET` and `RAZORPAY_WEBHOOK_SECRET` — billing provider secrets.
- `LAUNCH_FRONTEND_ORIGIN` — allowed browser origin (defaults to the local Vite origin where configured).

Do not commit `.env` files, tokens, repository deploy keys, student evidence, or production database dumps. Rotate any credential that was previously stored in source control.

## Database migrations

New migrations:

- `project-service/.../V2__project_workspace_and_evidence.sql`
- `interview-service/.../V2__role_and_project_linked_interviews.sql`

The uploaded services currently use Hibernate `ddl-auto: update` and have Flyway disabled. For a controlled production deployment, back up the database, run the V2 SQL through the normal migration process, verify schema state, then switch to validated migrations rather than relying on Hibernate updates.
