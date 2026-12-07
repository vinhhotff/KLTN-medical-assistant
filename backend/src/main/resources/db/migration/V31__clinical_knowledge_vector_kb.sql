-- V31__clinical_knowledge_vector_kb.sql
-- Strict Vector-RAG Clinical Knowledge Base grounded in WHO ICD-10, LOINC & QĐ 3280/QĐ-BYT.
-- Stores vectorized clinical knowledge chunks (diseases, lab indicators, triage guidelines)
-- so LLM only retrieves verified evidence from pgvector and paraphrases/synthesizes responses.

CREATE TABLE IF NOT EXISTS clinical_knowledge_chunks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    chunk_code VARCHAR(80) NOT NULL UNIQUE,
    chunk_type VARCHAR(30) NOT NULL CHECK (chunk_type IN ('ICD10_DISEASE', 'LOINC_LAB', 'TRIAGE_GUIDELINE')),
    code_ref VARCHAR(50),
    title VARCHAR(255) NOT NULL,
    specialty_slug VARCHAR(100),
    specialty_name VARCHAR(150),
    urgency_hint VARCHAR(30),
    content TEXT NOT NULL,
    source_authority VARCHAR(255) NOT NULL,
    embedding vector(1536),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- HNSW cosine index for fast semantic retrieval (< 5ms)
CREATE INDEX IF NOT EXISTS idx_clinical_knowledge_hnsw_cosine
    ON clinical_knowledge_chunks
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

CREATE INDEX IF NOT EXISTS idx_clinical_knowledge_type
    ON clinical_knowledge_chunks (chunk_type);

CREATE INDEX IF NOT EXISTS idx_clinical_knowledge_specialty
    ON clinical_knowledge_chunks (specialty_slug);

CREATE INDEX IF NOT EXISTS idx_clinical_knowledge_code_ref
    ON clinical_knowledge_chunks (code_ref);

COMMENT ON TABLE clinical_knowledge_chunks IS
    'Kho tri thức y khoa chuẩn đã vector hóa 1536 chiều (WHO ICD-10, LOINC, QĐ 3280/QĐ-BYT) phục vụ Strict Vector-RAG.';
