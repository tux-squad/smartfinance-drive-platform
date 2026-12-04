-- Migration Script to add inspection_verified flag to vehicles table (US-54)

ALTER TABLE vehicles ADD COLUMN IF NOT EXISTS inspection_verified BOOLEAN NOT NULL DEFAULT FALSE;
