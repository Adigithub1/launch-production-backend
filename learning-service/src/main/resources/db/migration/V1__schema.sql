CREATE TABLE courses(id BIGSERIAL PRIMARY KEY,title TEXT,
category TEXT,
stream TEXT,
description TEXT,
difficulty TEXT,
status TEXT,created_at TIMESTAMPTZ NOT NULL DEFAULT now(),updated_at TIMESTAMPTZ NOT NULL DEFAULT now());

-- Run once on local PostgreSQL 17 and on Neon.
-- Not needed if spring.jpa.hibernate.ddl-auto=update is already on (the GIN index below is still worth adding).

CREATE TABLE IF NOT EXISTS topic_resources (
    id               BIGSERIAL PRIMARY KEY,
    roadmap_key      VARCHAR(255)  NOT NULL,           -- '*' = shared by every roadmap
    node_key         VARCHAR(255)  NOT NULL,
    type             VARCHAR(255)  NOT NULL,           -- VIDEO | BOOK | PDF | ARTICLE | NOTE | OVERVIEW
    title            VARCHAR(500)  NOT NULL,
    provider         VARCHAR(255),
    url              VARCHAR(1000),                    -- external link, or /api/learning/resources/{id}/file for uploads
    duration_minutes INTEGER,
    sort_order       INTEGER       DEFAULT 0,
    content          TEXT,                             -- shown text (NOTE / OVERVIEW only)
    approved         BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_topic_resources_node ON topic_resources (node_key, roadmap_key);

CREATE TABLE IF NOT EXISTS resource_files (            -- uploaded PDFs
    resource_id  BIGINT PRIMARY KEY,
    file_name    VARCHAR(255),
    content_type VARCHAR(255),
    size_bytes   BIGINT,
    data         BYTEA NOT NULL
);

CREATE TABLE IF NOT EXISTS resource_chunks (           -- searchable passages for the AI tutor
    id            BIGSERIAL PRIMARY KEY,
    resource_id   BIGINT       NOT NULL,
    roadmap_key   VARCHAR(255) NOT NULL,
    node_key      VARCHAR(255) NOT NULL,
    seq           INTEGER      NOT NULL,
    page_number   INTEGER,                             -- PDFs
    start_seconds INTEGER,                             -- transcripts
    content       TEXT         NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_chunks_node     ON resource_chunks (node_key, roadmap_key);
CREATE INDEX IF NOT EXISTS idx_chunks_resource ON resource_chunks (resource_id);
CREATE INDEX IF NOT EXISTS idx_chunks_fts      ON resource_chunks USING GIN (to_tsvector('english', content));

CREATE TABLE IF NOT EXISTS student_notes (
    id          BIGSERIAL PRIMARY KEY,
    student_id  BIGINT       NOT NULL,
    roadmap_key VARCHAR(255) NOT NULL,
    node_key    VARCHAR(255) NOT NULL,
    content     TEXT,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (student_id, roadmap_key, node_key)
);
