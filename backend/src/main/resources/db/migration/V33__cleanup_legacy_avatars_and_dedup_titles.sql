-- ===================================================================
-- MediAssist-AI Flyway Migration: V33__cleanup_legacy_avatars_and_dedup_titles.sql
-- Description:
--   1. Guard idempotency for V26 doctor schedule v2 columns/table on legacy volumes.
--   2. Remove legacy Supabase Storage avatar URLs and assign local /avatars/doctors/*.svg assets.
--   3. Deduplicate repeated leading academic titles in users.full_name and doctor_profiles.bio.
-- ===================================================================

-- 1. Idempotent guard for V26 schedule columns & exception table
ALTER TABLE doctor_profiles
    ADD COLUMN IF NOT EXISTS slot_duration_minutes INT NOT NULL DEFAULT 30;

ALTER TABLE doctor_profiles
    ADD COLUMN IF NOT EXISTS buffer_time_minutes INT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS doctor_schedule_exceptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    doctor_profile_id UUID NOT NULL REFERENCES doctor_profiles(id) ON DELETE CASCADE,
    exception_date DATE NOT NULL,
    is_day_off BOOLEAN NOT NULL DEFAULT TRUE,
    custom_shifts_json TEXT NOT NULL DEFAULT '[]',
    reason VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_doctor_schedule_exception_date UNIQUE (doctor_profile_id, exception_date)
);

CREATE INDEX IF NOT EXISTS idx_doctor_schedule_exceptions_lookup
    ON doctor_schedule_exceptions(doctor_profile_id, exception_date);

ALTER TABLE doctor_schedule_slots
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_doctor_schedule_profile_active
    ON doctor_schedule_slots(doctor_profile_id, is_active, day_of_week, start_time);

-- 2. Scrub any legacy Supabase or known broken third-party image URLs
UPDATE users
SET avatar_url = NULL,
    updated_at = CURRENT_TIMESTAMP
WHERE avatar_url ILIKE '%supabase%'
   OR avatar_url ILIKE '%photo-1594824813576-a4c330df3d85%';

-- 3. Assign matching local clinical SVG portraits for seeded doctors missing a valid avatar
UPDATE users SET avatar_url = '/avatars/doctors/doc-01.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000010' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/default-female-1.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000011' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/doc-03.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000012' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/doc-10.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000013' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/default-male-1.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000014' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/doc-05.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000015' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/default-female-2.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000016' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/default-female-3.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000017' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/doc-07.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000018' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/default-male-2.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000019' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/default-male-3.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000020' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/doc-09.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000021' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/default-male-1.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000022' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

UPDATE users SET avatar_url = '/avatars/doctors/default-female-2.svg', updated_at = CURRENT_TIMESTAMP
WHERE id = 'b0000000-0000-0000-0000-000000000023' AND (avatar_url IS NULL OR BTRIM(avatar_url) = '');

-- Assign gender-matched local avatar to any other doctor lacking a custom avatar
UPDATE users u
SET avatar_url = CASE
        WHEN u.full_name ~* '(Thị|Hương|Thảo|Yến|Lan|Mai|Hà|Ngọc|Linh|Thủy|Bích|Hồng|Châu|Trang|Tâm)'
            THEN '/avatars/doctors/default-female-1.svg'
        ELSE '/avatars/doctors/default-male-2.svg'
    END,
    updated_at = CURRENT_TIMESTAMP
FROM doctor_profiles dp
WHERE dp.user_id = u.id
  AND (u.avatar_url IS NULL OR BTRIM(u.avatar_url) = '');

-- 4. Deduplicate academic_title accidentally stored at the start of users.full_name
UPDATE users u
SET full_name = BTRIM(REGEXP_REPLACE(
        u.full_name,
        '^(\s*(GS\.?\s*TS\.?\s*BS\.?|PGS\.?\s*TS\.?\s*BS\.?|TS\.?\s*BS\.?|ThS\.?\s*BS\.?|BS\.?\s*CKII\.?|BS\.?\s*CKI\.?|BS\.?)\s+)+',
        '',
        'i'
    )),
    updated_at = CURRENT_TIMESTAMP
FROM doctor_profiles dp
WHERE dp.user_id = u.id
  AND dp.academic_title IS NOT NULL
  AND BTRIM(dp.academic_title) <> ''
  AND LOWER(REGEXP_REPLACE(u.full_name, '[.\s]+', '', 'g')) LIKE LOWER(REGEXP_REPLACE(dp.academic_title, '[.\s]+', '', 'g')) || '%'
  AND BTRIM(REGEXP_REPLACE(
        u.full_name,
        '^(\s*(GS\.?\s*TS\.?\s*BS\.?|PGS\.?\s*TS\.?\s*BS\.?|TS\.?\s*BS\.?|ThS\.?\s*BS\.?|BS\.?\s*CKII\.?|BS\.?\s*CKI\.?|BS\.?)\s+)+',
        '',
        'i'
    )) <> '';

-- Deduplicate adjacent repeated academic title prefixes in bio line "• Bác sĩ: <title> <title> <name>"
UPDATE doctor_profiles
SET bio = REGEXP_REPLACE(
        bio,
        '(• Bác sĩ:\s*)(BS\.?\s*CKII\.?|BS\.?\s*CKI\.?|TS\.?\s*BS\.?|ThS\.?\s*BS\.?|PGS\.?\s*TS\.?\s*BS\.?)\s+\2\s+',
        '\1\2 ',
        'gi'
    ),
    updated_at = CURRENT_TIMESTAMP
WHERE bio ~* '• Bác sĩ:\s*(BS\.?\s*CKII\.?|BS\.?\s*CKI\.?|TS\.?\s*BS\.?|ThS\.?\s*BS\.?|PGS\.?\s*TS\.?\s*BS\.?)\s+\1\s+';
