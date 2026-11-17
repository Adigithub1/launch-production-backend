ALTER TABLE projects ADD COLUMN IF NOT EXISTS student_id BIGINT;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS student_roadmap_id BIGINT;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS roadmap_key TEXT;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS node_key TEXT;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS target_role TEXT;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS source_type TEXT;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS sequence_number INTEGER;
ALTER TABLE projects ADD COLUMN IF NOT EXISTS progress INTEGER NOT NULL DEFAULT 0;
CREATE UNIQUE INDEX IF NOT EXISTS uk_project_student_roadmap_node_idx
    ON projects(student_id, roadmap_key, node_key);

CREATE TABLE IF NOT EXISTS project_workspaces (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL,
    roadmap_key TEXT NOT NULL,
    node_key TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'NOT_STARTED',
    setup_passed BOOLEAN NOT NULL DEFAULT FALSE,
    completed_milestones TEXT,
    last_visited_task TEXT,
    notes TEXT,
    repository_url TEXT,
    private_repository BOOLEAN NOT NULL DEFAULT FALSE,
    commit_reference TEXT,
    demo_evidence TEXT,
    readme_evidence TEXT,
    tests_summary TEXT,
    explanation TEXT,
    ai_use_disclosure TEXT,
    secret_check_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    review_feedback TEXT,
    submission_version INTEGER NOT NULL DEFAULT 0,
    submitted_at TIMESTAMPTZ,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_workspace_student_roadmap_node UNIQUE(student_id, roadmap_key, node_key)
);
CREATE INDEX IF NOT EXISTS idx_project_workspace_student ON project_workspaces(student_id, roadmap_key);
