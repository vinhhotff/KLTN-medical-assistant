-- ===================================================================
-- MediAssist-AI Flyway Migration: V35__add_ai_trace_telemetry_columns.sql
-- Purpose:
--   Extend ai_token_usage with runtime execution telemetry for Admin FinOps:
--     1. latency_ms      : End-to-end LLM routing latency in milliseconds
--     2. token_source    : PROVIDER_API | ESTIMATED | LOCAL_ZERO
--     3. rotation_trace  : Full provider/model attempt sequence on failover
--     4. error_message   : Concise failure/rate-limit reason for debugging
--     5. prompt_preview  : PII-masked excerpt of the clinical prompt
--     6. fallback_used   : Flag indicating failover/offline fallback occurred
-- ===================================================================

ALTER TABLE ai_token_usage
    ADD COLUMN IF NOT EXISTS latency_ms BIGINT,
    ADD COLUMN IF NOT EXISTS token_source VARCHAR(30) DEFAULT 'ESTIMATED',
    ADD COLUMN IF NOT EXISTS rotation_trace TEXT,
    ADD COLUMN IF NOT EXISTS error_message TEXT,
    ADD COLUMN IF NOT EXISTS prompt_preview VARCHAR(300),
    ADD COLUMN IF NOT EXISTS fallback_used BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX IF NOT EXISTS idx_ai_token_fallback_used
    ON ai_token_usage(fallback_used)
    WHERE fallback_used = TRUE;

UPDATE ai_token_usage
SET token_source = CASE
        WHEN model_name ILIKE '%deterministic%' OR model_name ILIKE '%offline%' THEN 'LOCAL_ZERO'
        ELSE 'ESTIMATED'
    END
WHERE token_source IS NULL OR token_source = '';
