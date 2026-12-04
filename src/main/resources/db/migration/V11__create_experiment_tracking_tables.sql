-- Migration Script to create experiment_events and experiment_assignments tables (US-46, US-48, US-49)

CREATE TABLE IF NOT EXISTS experiment_events (
    event_id UUID PRIMARY KEY,
    experiment_code VARCHAR(20) NOT NULL,
    variant VARCHAR(30) NOT NULL,
    participant_id VARCHAR(100) NOT NULL,
    event_name VARCHAR(64) NOT NULL,
    platform VARCHAR(20) NOT NULL DEFAULT 'WEB',
    metadata_json TEXT NOT NULL DEFAULT '{}',
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_exp_events_code_occurred ON experiment_events(experiment_code, occurred_at);
CREATE INDEX IF NOT EXISTS idx_exp_events_participant ON experiment_events(participant_id);

CREATE TABLE IF NOT EXISTS experiment_assignments (
    id UUID PRIMARY KEY,
    participant_id VARCHAR(100) NOT NULL,
    experiment_code VARCHAR(20) NOT NULL,
    variant VARCHAR(30) NOT NULL,
    assigned_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_exp_assignment_participant_code UNIQUE (participant_id, experiment_code)
);

CREATE INDEX IF NOT EXISTS idx_exp_assign_participant ON experiment_assignments(participant_id);
