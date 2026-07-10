CREATE TABLE registration_requests (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL,
    confirmed_at TIMESTAMP,
    CONSTRAINT check_registration_request_email_format CHECK (email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$'),
    CONSTRAINT check_registration_request_role CHECK (role IN ('STUDENT', 'TEACHER')),
    CONSTRAINT check_registration_request_status CHECK (status IN ('PENDING', 'COMPLETED', 'EXPIRED', 'EMAIL_FAILED'))
);

CREATE TABLE registration_request_groups (
    registration_request_id BIGINT NOT NULL,
    group_id BIGINT NOT NULL,
    PRIMARY KEY (registration_request_id, group_id),
    CONSTRAINT fk_registration_request_groups_request
        FOREIGN KEY (registration_request_id) REFERENCES registration_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_registration_request_groups_group
        FOREIGN KEY (group_id) REFERENCES groups(id) ON DELETE RESTRICT
);

CREATE INDEX idx_registration_requests_status_expiry
    ON registration_requests(status, expires_at);
