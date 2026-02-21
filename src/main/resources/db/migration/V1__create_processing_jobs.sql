SELECT pg_advisory_lock(92133701);

CREATE TABLE IF NOT EXISTS processing_jobs (
    id UUID PRIMARY KEY,
    original_filename VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL CHECK (status IN ('pending', 'processing', 'completed', 'failed', 'partial_failure')),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

SELECT pg_advisory_unlock(92133701);
