-- Migration Script to add sandbox, reminder_consent, and reminder_sent to test_drives (US-39, US-40)

ALTER TABLE test_drives ADD COLUMN IF NOT EXISTS sandbox BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE test_drives ADD COLUMN IF NOT EXISTS reminder_consent BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE test_drives ADD COLUMN IF NOT EXISTS reminder_sent BOOLEAN NOT NULL DEFAULT FALSE;
