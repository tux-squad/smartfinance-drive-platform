-- Migration Script to create vehicle_action_logs table for dealer action history and daysOnLot (US-31)

CREATE TABLE IF NOT EXISTS vehicle_action_logs (
    id UUID PRIMARY KEY,
    vehicle_id UUID NOT NULL,
    action_type VARCHAR(40) NOT NULL,
    previous_value VARCHAR(120),
    new_value VARCHAR(120),
    days_on_lot BIGINT,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_vehicle_action_logs_vehicle ON vehicle_action_logs(vehicle_id, occurred_at);
