-- =============================================================================
-- Digital Certificate Request, Approval, Signature & Verification System
-- V1: Initial Normalized MySQL 8 Schema (15 Tables)
-- =============================================================================

-- 1. students
CREATE TABLE students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    registration_number VARCHAR(50) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(180) NOT NULL,
    mobile_number VARCHAR(25),
    department VARCHAR(120) NOT NULL,
    course VARCHAR(120) NOT NULL,
    academic_year VARCHAR(30) NOT NULL,
    admission_year INT NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    must_change_password BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_students_reg_no UNIQUE (registration_number),
    CONSTRAINT uk_students_email UNIQUE (email),
    INDEX idx_students_dept_course (department, course),
    INDEX idx_students_active (active, deleted),
    INDEX idx_students_name (full_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. certificate_types (15 predefined college certificate types)
CREATE TABLE certificate_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(150) NOT NULL,
    short_description VARCHAR(500) NOT NULL,
    category VARCHAR(80) NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_cert_types_code UNIQUE (code),
    CONSTRAINT uk_cert_types_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. certificate_templates (read-only predefined templates linked 1:1 with types)
CREATE TABLE certificate_templates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    certificate_type_id BIGINT NOT NULL,
    template_code VARCHAR(60) NOT NULL,
    heading VARCHAR(200) NOT NULL,
    body_template LONGTEXT NOT NULL,
    fields_schema_json LONGTEXT NOT NULL,
    footer_note VARCHAR(500) NULL,
    version INT NOT NULL DEFAULT 1,
    immutable BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_cert_templates_type UNIQUE (certificate_type_id),
    CONSTRAINT uk_cert_templates_code UNIQUE (template_code),
    CONSTRAINT fk_cert_templates_type FOREIGN KEY (certificate_type_id) REFERENCES certificate_types(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. certificate_requests
CREATE TABLE certificate_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_number VARCHAR(50) NOT NULL,
    student_id BIGINT NOT NULL,
    certificate_type_id BIGINT NOT NULL,
    certificate_template_id BIGINT NOT NULL,
    status VARCHAR(40) NOT NULL,
    custom_heading VARCHAR(200) NOT NULL,
    rendered_body LONGTEXT NOT NULL,
    custom_footer_note VARCHAR(500) NULL,
    content_locked BOOLEAN NOT NULL DEFAULT FALSE,
    content_version INT NOT NULL DEFAULT 1,
    content_checksum VARCHAR(64) NULL,
    admin_comments TEXT NULL,
    rejection_reason TEXT NULL,
    rejected_by_name VARCHAR(150) NULL,
    rejected_by_role VARCHAR(40) NULL,
    rejected_at DATETIME(6) NULL,
    reviewed_by VARCHAR(180) NULL,
    reviewed_at DATETIME(6) NULL,
    workflow_started_at DATETIME(6) NULL,
    first_signed_at DATETIME(6) NULL,
    second_signed_at DATETIME(6) NULL,
    issued_at DATETIME(6) NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_cert_requests_number UNIQUE (request_number),
    CONSTRAINT fk_cert_requests_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_cert_requests_type FOREIGN KEY (certificate_type_id) REFERENCES certificate_types(id),
    CONSTRAINT fk_cert_requests_template FOREIGN KEY (certificate_template_id) REFERENCES certificate_templates(id),
    INDEX idx_cert_requests_status (status),
    INDEX idx_cert_requests_student (student_id, created_at),
    INDEX idx_cert_requests_type (certificate_type_id),
    INDEX idx_cert_requests_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. certificate_request_fields (dynamic template field values submitted per request)
CREATE TABLE certificate_request_fields (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    field_key VARCHAR(80) NOT NULL,
    field_label VARCHAR(150) NOT NULL,
    field_value TEXT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_req_field_key UNIQUE (request_id, field_key),
    CONSTRAINT fk_req_fields_request FOREIGN KEY (request_id) REFERENCES certificate_requests(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. certificate_signatories (2 manually assigned signatories per request)
CREATE TABLE certificate_signatories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    signatory_order INT NOT NULL,
    signatory_name VARCHAR(150) NOT NULL,
    designation VARCHAR(150) NOT NULL,
    email VARCHAR(180) NOT NULL,
    decision VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    decision_comments TEXT NULL,
    decided_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_req_signatory_order UNIQUE (request_id, signatory_order),
    CONSTRAINT fk_signatories_request FOREIGN KEY (request_id) REFERENCES certificate_requests(id) ON DELETE CASCADE,
    INDEX idx_signatories_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. certificate_signatures (captured handwritten signature image metadata)
CREATE TABLE certificate_signatures (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    signatory_id BIGINT NOT NULL,
    signatory_order INT NOT NULL,
    signatory_name VARCHAR(150) NOT NULL,
    designation VARCHAR(150) NOT NULL,
    email VARCHAR(180) NOT NULL,
    signature_image_path VARCHAR(500) NOT NULL,
    signature_sha256 VARCHAR(64) NOT NULL,
    signed_content_version INT NOT NULL,
    signed_content_checksum VARCHAR(64) NULL,
    ip_address VARCHAR(64) NULL,
    user_agent VARCHAR(500) NULL,
    signed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_signature_signatory UNIQUE (signatory_id),
    CONSTRAINT uk_signature_req_order UNIQUE (request_id, signatory_order),
    CONSTRAINT fk_signatures_request FOREIGN KEY (request_id) REFERENCES certificate_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_signatures_signatory FOREIGN KEY (signatory_id) REFERENCES certificate_signatories(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. signing_tokens (only SHA-256 hash stored; single-use, expiring)
CREATE TABLE signing_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    signatory_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    used_at DATETIME(6) NULL,
    invalidated BOOLEAN NOT NULL DEFAULT FALSE,
    invalidated_reason VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_signing_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_signing_tokens_request FOREIGN KEY (request_id) REFERENCES certificate_requests(id) ON DELETE CASCADE,
    CONSTRAINT fk_signing_tokens_signatory FOREIGN KEY (signatory_id) REFERENCES certificate_signatories(id) ON DELETE CASCADE,
    INDEX idx_signing_tokens_expiry (expires_at, invalidated)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. issued_certificates
CREATE TABLE issued_certificates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    certificate_number VARCHAR(60) NOT NULL,
    request_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    certificate_type_id BIGINT NOT NULL,
    pdf_file_path VARCHAR(500) NOT NULL,
    pdf_sha256 VARCHAR(64) NOT NULL,
    qr_code_path VARCHAR(500) NOT NULL,
    verification_url VARCHAR(500) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ISSUED',
    issued_by VARCHAR(180) NOT NULL,
    issued_at DATETIME(6) NOT NULL,
    revoked_at DATETIME(6) NULL,
    revoked_by VARCHAR(180) NULL,
    revocation_reason TEXT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_issued_cert_number UNIQUE (certificate_number),
    CONSTRAINT uk_issued_cert_request UNIQUE (request_id),
    CONSTRAINT fk_issued_cert_request FOREIGN KEY (request_id) REFERENCES certificate_requests(id),
    CONSTRAINT fk_issued_cert_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_issued_cert_type FOREIGN KEY (certificate_type_id) REFERENCES certificate_types(id),
    INDEX idx_issued_cert_status (status),
    INDEX idx_issued_cert_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. certificate_verification (public snapshot + audit counter, strictly non-sensitive)
CREATE TABLE certificate_verification (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    issued_certificate_id BIGINT NOT NULL,
    certificate_number VARCHAR(60) NOT NULL,
    status VARCHAR(30) NOT NULL,
    student_name VARCHAR(150) NOT NULL,
    registration_number VARCHAR(50) NOT NULL,
    course VARCHAR(120) NOT NULL,
    department VARCHAR(120) NOT NULL,
    certificate_type_name VARCHAR(150) NOT NULL,
    college_name VARCHAR(200) NOT NULL,
    issue_date DATETIME(6) NOT NULL,
    first_signatory_name VARCHAR(150) NOT NULL,
    first_signatory_designation VARCHAR(150) NOT NULL,
    second_signatory_name VARCHAR(150) NOT NULL,
    second_signatory_designation VARCHAR(150) NOT NULL,
    revoked_at DATETIME(6) NULL,
    verification_count BIGINT NOT NULL DEFAULT 0,
    last_verified_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_cert_verif_issued UNIQUE (issued_certificate_id),
    CONSTRAINT uk_cert_verif_number UNIQUE (certificate_number),
    CONSTRAINT fk_cert_verif_issued FOREIGN KEY (issued_certificate_id) REFERENCES issued_certificates(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. request_messages (request-specific chat)
CREATE TABLE request_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    sender_name VARCHAR(150) NOT NULL,
    sender_email VARCHAR(180) NOT NULL,
    sender_role VARCHAR(40) NOT NULL,
    message_body TEXT NOT NULL,
    system_message BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_req_messages_request FOREIGN KEY (request_id) REFERENCES certificate_requests(id) ON DELETE CASCADE,
    INDEX idx_req_messages_req_time (request_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. request_status_history (visual timeline for every request)
CREATE TABLE request_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    action_name VARCHAR(120) NOT NULL,
    previous_status VARCHAR(40) NULL,
    new_status VARCHAR(40) NOT NULL,
    performed_by VARCHAR(150) NOT NULL,
    performed_role VARCHAR(40) NOT NULL,
    comments TEXT NULL,
    rejection_reason TEXT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_status_history_request FOREIGN KEY (request_id) REFERENCES certificate_requests(id) ON DELETE CASCADE,
    INDEX idx_status_history_req_time (request_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. email_notifications (Resend API delivery log & retry tracking)
CREATE TABLE email_notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    idempotency_key VARCHAR(120) NOT NULL,
    request_id BIGINT NULL,
    request_number VARCHAR(50) NULL,
    recipient_email VARCHAR(180) NOT NULL,
    recipient_name VARCHAR(150) NULL,
    subject VARCHAR(255) NOT NULL,
    template_name VARCHAR(100) NOT NULL,
    html_body LONGTEXT NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    provider VARCHAR(30) NOT NULL DEFAULT 'resend',
    provider_message_id VARCHAR(120) NULL,
    retry_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 3,
    permanent_failure BOOLEAN NOT NULL DEFAULT FALSE,
    last_error TEXT NULL,
    last_retry_at DATETIME(6) NULL,
    sent_at DATETIME(6) NULL,
    delivered_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_email_idempotency UNIQUE (idempotency_key),
    CONSTRAINT fk_email_request FOREIGN KEY (request_id) REFERENCES certificate_requests(id) ON DELETE SET NULL,
    INDEX idx_email_status_retry (status, permanent_failure, retry_count),
    INDEX idx_email_provider_id (provider_message_id),
    INDEX idx_email_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. audit_logs
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_number VARCHAR(50) NULL,
    action_name VARCHAR(120) NOT NULL,
    entity_type VARCHAR(80) NULL,
    entity_id VARCHAR(80) NULL,
    previous_status VARCHAR(40) NULL,
    new_status VARCHAR(40) NULL,
    performed_by VARCHAR(180) NOT NULL,
    user_role VARCHAR(40) NOT NULL,
    ip_address VARCHAR(64) NULL,
    comments TEXT NULL,
    rejection_reason TEXT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_audit_req_no (request_number),
    INDEX idx_audit_action (action_name),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. admin_configuration (non-secret runtime metadata; credentials remain in application.yml/env)
CREATE TABLE admin_configuration (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_key VARCHAR(100) NOT NULL,
    config_value VARCHAR(500) NULL,
    description VARCHAR(255) NULL,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_admin_config_key UNIQUE (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
