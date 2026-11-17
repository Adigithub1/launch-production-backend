-- Topic-first LAUNCH learning model. PostgreSQL 17 / Neon compatible.
-- Shared content is versioned separately from student activity.

CREATE TABLE IF NOT EXISTS subjects (
  id BIGSERIAL PRIMARY KEY,
  slug VARCHAR(120) NOT NULL UNIQUE,
  name VARCHAR(200) NOT NULL,
  description TEXT,
  sort_order INTEGER NOT NULL DEFAULT 0,
  active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS topics (
  id BIGSERIAL PRIMARY KEY,
  subject_id BIGINT NOT NULL REFERENCES subjects(id),
  slug VARCHAR(160) NOT NULL UNIQUE,
  title VARCHAR(240) NOT NULL,
  outcome TEXT NOT NULL,
  level VARCHAR(40) NOT NULL,
  estimated_minutes INTEGER NOT NULL CHECK (estimated_minutes >= 0),
  stable_key VARCHAR(160) NOT NULL UNIQUE,
  archived_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS topic_prerequisites (
  topic_id BIGINT NOT NULL REFERENCES topics(id) ON DELETE CASCADE,
  prerequisite_topic_id BIGINT NOT NULL REFERENCES topics(id),
  PRIMARY KEY(topic_id, prerequisite_topic_id),
  CHECK(topic_id <> prerequisite_topic_id)
);

CREATE TABLE IF NOT EXISTS topic_versions (
  id BIGSERIAL PRIMARY KEY,
  topic_id BIGINT NOT NULL REFERENCES topics(id),
  version_number INTEGER NOT NULL,
  workflow_state VARCHAR(30) NOT NULL CHECK (workflow_state IN ('DRAFT','PREVIEW','IN_REVIEW','PUBLISHED','ARCHIVED')),
  completion_policy JSONB NOT NULL DEFAULT '{}'::jsonb,
  reviewed_by VARCHAR(240),
  reviewed_at TIMESTAMPTZ,
  published_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE(topic_id, version_number)
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_topic_one_published_version ON topic_versions(topic_id) WHERE workflow_state = 'PUBLISHED';

CREATE TABLE IF NOT EXISTS lessons (
  id BIGSERIAL PRIMARY KEY,
  topic_version_id BIGINT NOT NULL REFERENCES topic_versions(id) ON DELETE CASCADE,
  stable_key VARCHAR(180) NOT NULL,
  title VARCHAR(240) NOT NULL,
  position INTEGER NOT NULL,
  estimated_minutes INTEGER NOT NULL DEFAULT 0,
  reviewed_note_markdown TEXT,
  sources_markdown TEXT,
  last_reviewed_at TIMESTAMPTZ,
  UNIQUE(topic_version_id, stable_key),
  UNIQUE(topic_version_id, position)
);

CREATE TABLE IF NOT EXISTS resources (
  id BIGSERIAL PRIMARY KEY,
  lesson_id BIGINT NOT NULL REFERENCES lessons(id) ON DELETE CASCADE,
  resource_type VARCHAR(30) NOT NULL CHECK(resource_type IN ('VIDEO','ARTICLE','DOCUMENT','PDF','DIAGRAM','PLAYLIST')),
  title VARCHAR(400) NOT NULL,
  provider VARCHAR(200),
  external_id VARCHAR(400),
  external_url VARCHAR(1200),
  hosted_asset_key VARCHAR(600),
  language VARCHAR(80),
  duration_seconds INTEGER,
  captions_available BOOLEAN NOT NULL DEFAULT FALSE,
  transcript_available BOOLEAN NOT NULL DEFAULT FALSE,
  requirement VARCHAR(30) NOT NULL DEFAULT 'SUPPLEMENTARY' CHECK(requirement IN ('REQUIRED','SUPPLEMENTARY')),
  permission_type VARCHAR(40) NOT NULL DEFAULT 'EXTERNAL_LINK' CHECK(permission_type IN ('EXTERNAL_LINK','AUTHORISED_UPLOAD','LICENSED')),
  rights_note TEXT,
  availability VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE' CHECK(availability IN ('UPLOADING','PROCESSING','AVAILABLE','FAILED','UNAVAILABLE')),
  playback_tracking VARCHAR(30) NOT NULL DEFAULT 'MANUAL_REVIEW' CHECK(playback_tracking IN ('POSITION_SUPPORTED','MANUAL_REVIEW','NONE')),
  last_checked_at TIMESTAMPTZ,
  position INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS books (
  id BIGSERIAL PRIMARY KEY,
  isbn VARCHAR(40),
  title VARCHAR(400) NOT NULL,
  author VARCHAR(400) NOT NULL,
  edition VARCHAR(120),
  language VARCHAR(80),
  publisher VARCHAR(240),
  source_url VARCHAR(1200),
  hosted_asset_key VARCHAR(600),
  access_type VARCHAR(30) NOT NULL CHECK(access_type IN ('EXTERNAL_LINK','AUTHORISED_UPLOAD','LICENSED')),
  rights_note TEXT
);

CREATE TABLE IF NOT EXISTS reading_assignments (
  id BIGSERIAL PRIMARY KEY,
  lesson_id BIGINT NOT NULL REFERENCES lessons(id) ON DELETE CASCADE,
  book_id BIGINT NOT NULL REFERENCES books(id),
  chapter_reference VARCHAR(400) NOT NULL,
  page_range VARCHAR(80),
  importance VARCHAR(30) NOT NULL CHECK(importance IN ('ESSENTIAL','FURTHER_READING')),
  position INTEGER NOT NULL DEFAULT 0,
  UNIQUE(lesson_id, book_id, chapter_reference)
);

CREATE TABLE IF NOT EXISTS practice_items (
  id BIGSERIAL PRIMARY KEY,
  lesson_id BIGINT NOT NULL REFERENCES lessons(id) ON DELETE CASCADE,
  practice_type VARCHAR(40) NOT NULL CHECK(practice_type IN ('KNOWLEDGE_CHECK','EXPLANATION','SQL','CODING','PRACTICAL_TASK','PROJECT_APPLICATION')),
  prompt TEXT NOT NULL,
  specification JSONB NOT NULL DEFAULT '{}'::jsonb,
  evaluation_method VARCHAR(40) NOT NULL CHECK(evaluation_method IN ('EXECUTED_TESTS','RUBRIC_REVIEW','AI_FEEDBACK','SELF_CHECK','HUMAN_REVIEW')),
  required BOOLEAN NOT NULL DEFAULT TRUE,
  position INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS learning_paths (
  id BIGSERIAL PRIMARY KEY,
  slug VARCHAR(180) NOT NULL UNIQUE,
  title VARCHAR(300) NOT NULL,
  description TEXT,
  status VARCHAR(30) NOT NULL DEFAULT 'PUBLISHED'
);
CREATE TABLE IF NOT EXISTS learning_path_topics (
  path_id BIGINT NOT NULL REFERENCES learning_paths(id) ON DELETE CASCADE,
  topic_id BIGINT NOT NULL REFERENCES topics(id),
  position INTEGER NOT NULL,
  required BOOLEAN NOT NULL DEFAULT TRUE,
  PRIMARY KEY(path_id, topic_id),
  UNIQUE(path_id, position)
);

CREATE TABLE IF NOT EXISTS project_topic_links (
  id BIGSERIAL PRIMARY KEY,
  project_key VARCHAR(200) NOT NULL,
  milestone_key VARCHAR(200) NOT NULL,
  topic_id BIGINT NOT NULL REFERENCES topics(id),
  relation_type VARCHAR(30) NOT NULL DEFAULT 'APPLIES' CHECK(relation_type IN ('PREPARES','APPLIES','REVIEWS')),
  UNIQUE(project_key, milestone_key, topic_id)
);

CREATE TABLE IF NOT EXISTS student_topic_progress (
  student_id BIGINT NOT NULL,
  topic_id BIGINT NOT NULL REFERENCES topics(id),
  content_version_id BIGINT REFERENCES topic_versions(id),
  status VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED' CHECK(status IN ('NOT_STARTED','IN_PROGRESS','COMPLETED')),
  percent INTEGER NOT NULL DEFAULT 0 CHECK(percent BETWEEN 0 AND 100),
  needs_review BOOLEAN NOT NULL DEFAULT FALSE,
  started_at TIMESTAMPTZ,
  completed_at TIMESTAMPTZ,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY(student_id, topic_id)
);

CREATE TABLE IF NOT EXISTS resource_activity (
  student_id BIGINT NOT NULL,
  resource_id BIGINT NOT NULL REFERENCES resources(id),
  reviewed BOOLEAN NOT NULL DEFAULT FALSE,
  review_label VARCHAR(120),
  last_position_seconds INTEGER,
  last_opened_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY(student_id, resource_id)
);

CREATE TABLE IF NOT EXISTS practice_attempts (
  id BIGSERIAL PRIMARY KEY,
  student_id BIGINT NOT NULL,
  practice_item_id BIGINT NOT NULL REFERENCES practice_items(id),
  content_version_id BIGINT NOT NULL REFERENCES topic_versions(id),
  answer_text TEXT,
  submitted_artifact_key VARCHAR(600),
  evaluation_method VARCHAR(40) NOT NULL,
  evaluation_label VARCHAR(160) NOT NULL,
  score NUMERIC(6,2),
  feedback TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS student_topic_notes (
  student_id BIGINT NOT NULL,
  topic_id BIGINT NOT NULL REFERENCES topics(id),
  lesson_id BIGINT REFERENCES lessons(id),
  content TEXT NOT NULL DEFAULT '',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY(student_id, topic_id)
);

CREATE TABLE IF NOT EXISTS bookmarks (
  student_id BIGINT NOT NULL,
  target_type VARCHAR(20) NOT NULL CHECK(target_type IN ('TOPIC','RESOURCE','READING')),
  target_id VARCHAR(120) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY(student_id, target_type, target_id)
);

-- Preserve the legacy course table and records throughout the transition.
CREATE TABLE IF NOT EXISTS learning_courses (
  id BIGSERIAL PRIMARY KEY,
  student_id BIGINT,
  student_roadmap_id BIGINT,
  roadmap_key VARCHAR(255),
  node_key VARCHAR(255),
  title VARCHAR(500),
  category VARCHAR(255),
  difficulty VARCHAR(100),
  duration_minutes INTEGER,
  sequence_number INTEGER,
  progress INTEGER,
  status VARCHAR(80),
  source_type VARCHAR(80)
);

-- Explicit mapping prevents unsafe title-only merges during legacy migration.
CREATE TABLE IF NOT EXISTS legacy_course_topic_map (
  roadmap_key VARCHAR(255) NOT NULL,
  node_key VARCHAR(255) NOT NULL,
  topic_id BIGINT NOT NULL REFERENCES topics(id),
  reviewed_by VARCHAR(240) NOT NULL,
  reviewed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY(roadmap_key, node_key)
);

ALTER TABLE IF EXISTS learning_courses ADD COLUMN IF NOT EXISTS topic_id BIGINT REFERENCES topics(id);
ALTER TABLE IF EXISTS learning_courses ADD COLUMN IF NOT EXISTS migrated_to_topic_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_topics_subject ON topics(subject_id);
CREATE INDEX IF NOT EXISTS idx_lessons_version ON lessons(topic_version_id, position);
CREATE INDEX IF NOT EXISTS idx_resources_lesson ON resources(lesson_id, position);
CREATE INDEX IF NOT EXISTS idx_progress_student ON student_topic_progress(student_id, status);
CREATE INDEX IF NOT EXISTS idx_notes_student ON student_topic_notes(student_id, updated_at DESC);
