CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS repositories (
    id BIGSERIAL PRIMARY KEY,
    owner VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    full_name VARCHAR(511) NOT NULL,
    description TEXT,
    default_branch VARCHAR(255) NOT NULL,
    language VARCHAR(100),
    stars INTEGER NOT NULL DEFAULT 0,
    forks INTEGER NOT NULL DEFAULT 0,
    url VARCHAR(512) NOT NULL,
    indexed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (full_name, default_branch)
);

CREATE TABLE IF NOT EXISTS code_chunks (
    id BIGSERIAL PRIMARY KEY,
    repository_id BIGINT NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    file_path VARCHAR(1024) NOT NULL,
    chunk_index INTEGER NOT NULL,
    content TEXT NOT NULL,
    file_sha VARCHAR(64),
    embedding vector(768),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (repository_id, file_path, chunk_index)
);

CREATE INDEX IF NOT EXISTS idx_code_chunks_repo_id
    ON code_chunks (repository_id);

CREATE INDEX IF NOT EXISTS idx_code_chunks_embedding_hnsw
    ON code_chunks USING hnsw (embedding vector_cosine_ops);

CREATE TABLE IF NOT EXISTS indexing_jobs (
    job_id VARCHAR(64) PRIMARY KEY,
    repository VARCHAR(511) NOT NULL,
    branch VARCHAR(255),
    status VARCHAR(32) NOT NULL,
    files_processed INTEGER,
    chunks_stored INTEGER,
    embeddings_generated BOOLEAN,
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_indexing_jobs_created_at
    ON indexing_jobs (created_at DESC);

CREATE TABLE IF NOT EXISTS analysis_history (
    id BIGSERIAL PRIMARY KEY,
    kind VARCHAR(32) NOT NULL,
    repository VARCHAR(511) NOT NULL,
    target VARCHAR(511),
    model VARCHAR(128) NOT NULL,
    prompt_summary TEXT,
    output TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_analysis_history_created_at
    ON analysis_history (created_at DESC);
