-- Migration Script to add contact_consent flag to simulations table (US-32)

ALTER TABLE simulations ADD COLUMN IF NOT EXISTS contact_consent BOOLEAN NOT NULL DEFAULT FALSE;
