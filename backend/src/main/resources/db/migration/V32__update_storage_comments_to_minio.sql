-- ===================================================================
-- V32: Update PostgreSQL column catalog comments from legacy cloud storage to MinIO S3
-- Keeps V20 and V25 Flyway migration checksums immutable for validate-on-migrate=true.
-- ===================================================================

COMMENT ON COLUMN medical_documents.storage_path IS
    'Object key trong bucket MinIO S3 PRIVATE (vd patients/{userId}/{random}_{ten}) hoặc đường dẫn local /uploads/... (fallback dev). Không bao giờ trả ra API.';

COMMENT ON COLUMN doctor_profiles.license_document_storage_path IS
    'Object key trong bucket MinIO S3 PRIVATE (vd doctor-licenses/{doctorId}/{random}_{ten}) hoặc đường dẫn local /uploads/... (fallback dev). Không bao giờ trả ra API.';
