CREATE TABLE partners (
    id BIGSERIAL PRIMARY KEY,
    external_id VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    technical_email VARCHAR(200) NOT NULL,
    support_email VARCHAR(200) NOT NULL,
    max_connections INTEGER NOT NULL CHECK (max_connections BETWEEN 1 AND 1000),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE integration_applications (
    id BIGSERIAL PRIMARY KEY,
    partner_id BIGINT NOT NULL REFERENCES partners(id),
    reference_number VARCHAR(40) NOT NULL UNIQUE,
    contact_name VARCHAR(120) NOT NULL,
    contact_email VARCHAR(200) NOT NULL,
    priority INTEGER NOT NULL CHECK (priority BETWEEN 1 AND 5),
    status VARCHAR(30) NOT NULL,
    decision_reason VARCHAR(500),
    submitted_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status_updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_integration_app_partner_status ON integration_applications(partner_id, status);
CREATE INDEX idx_partners_external_id ON partners(external_id);

