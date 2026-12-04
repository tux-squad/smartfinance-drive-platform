-- Migration Script to add sandbox flag to credit_applications for experiment isolation (US-26)

ALTER TABLE credit_applications ADD COLUMN IF NOT EXISTS sandbox BOOLEAN NOT NULL DEFAULT FALSE;
