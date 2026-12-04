-- Migration Script to create demo_requests table for B2B dealership demo requests (US-28)

CREATE TABLE IF NOT EXISTS demo_requests (
    id UUID PRIMARY KEY,
    contact_name VARCHAR(120) NOT NULL,
    dealership_name VARCHAR(150) NOT NULL,
    dealership_type VARCHAR(50) NOT NULL,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(25),
    plan_id BIGINT,
    notes VARCHAR(500),
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_demo_requests_email ON demo_requests(email);
