-- V36: Remove Vital Signs / NEWS-2 and E-Prescription tables & columns
-- Preserves V1..V35 Flyway migration checksums untouched.

DROP TABLE IF EXISTS prescription_items CASCADE;
DROP TABLE IF EXISTS prescriptions CASCADE;

ALTER TABLE appointments
    DROP COLUMN IF EXISTS vital_signs_json,
    DROP COLUMN IF EXISTS prescription_json;
