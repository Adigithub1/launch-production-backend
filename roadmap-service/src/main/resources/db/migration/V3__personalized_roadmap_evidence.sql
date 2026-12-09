-- Persist the profile evidence and generated results used by the roadmap overview.
-- Safe to run against databases that Hibernate has already updated.
ALTER TABLE roadmaps ADD COLUMN IF NOT EXISTS roadmap_key VARCHAR(160);
ALTER TABLE roadmaps ADD COLUMN IF NOT EXISTS technology_stack VARCHAR(30);

CREATE TABLE IF NOT EXISTS roadmap_current_skills (
    roadmap_id BIGINT NOT NULL REFERENCES roadmaps(id) ON DELETE CASCADE,
    display_order INTEGER NOT NULL,
    skill_name TEXT NOT NULL,
    PRIMARY KEY (roadmap_id, display_order)
);

CREATE TABLE IF NOT EXISTS roadmap_missing_skills (
    roadmap_id BIGINT NOT NULL REFERENCES roadmaps(id) ON DELETE CASCADE,
    display_order INTEGER NOT NULL,
    skill_name TEXT NOT NULL,
    PRIMARY KEY (roadmap_id, display_order)
);

CREATE TABLE IF NOT EXISTS roadmap_projects (
    roadmap_id BIGINT NOT NULL REFERENCES roadmaps(id) ON DELETE CASCADE,
    display_order INTEGER NOT NULL,
    project_name TEXT NOT NULL,
    PRIMARY KEY (roadmap_id, display_order)
);

CREATE INDEX IF NOT EXISTS idx_roadmaps_roadmap_key ON roadmaps(roadmap_key);
