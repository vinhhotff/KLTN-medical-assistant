-- ===================================================================
-- MediAssist-AI Flyway Migration: V37__remove_queue_checkin_and_noshow.sql
-- Remove queue numbers, check-in workflow (CHECKED_IN / checked_in_at),
-- and NO_SHOW status from appointments.
-- Preserves V1..V36 Flyway migration checksums untouched.
-- ===================================================================

UPDATE appointments SET status = 'SCHEDULED' WHERE status = 'CHECKED_IN';
UPDATE appointments SET status = 'CANCELLED' WHERE status = 'NO_SHOW';

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'appointments_status_check'
    ) THEN
        ALTER TABLE appointments DROP CONSTRAINT appointments_status_check;
    END IF;
    ALTER TABLE appointments
        ADD CONSTRAINT appointments_status_check
        CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'));
END $$;

ALTER TABLE appointments
    DROP COLUMN IF EXISTS queue_number,
    DROP COLUMN IF EXISTS checked_in_at;
