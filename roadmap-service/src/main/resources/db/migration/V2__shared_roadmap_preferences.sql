CREATE TABLE IF NOT EXISTS student_roadmap_preferences (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL UNIQUE,
    roadmap_view VARCHAR(16) NOT NULL DEFAULT 'overview',
    CONSTRAINT ck_student_roadmap_view CHECK (roadmap_view IN ('overview', 'map'))
);
