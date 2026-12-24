CREATE TABLE sys_config (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    scope_type VARCHAR(24) NOT NULL,
    scope_id BIGINT UNSIGNED NULL,
    config_key VARCHAR(100) NOT NULL,
    config_type VARCHAR(24) NOT NULL,
    config_value TEXT NULL,
    version INT UNSIGNED NOT NULL DEFAULT 1,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    updated_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_config_scope_key (scope_type, scope_id, config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE file_upload_session (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    upload_no VARCHAR(64) NOT NULL,
    object_key VARCHAR(500) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    expected_mime VARCHAR(100) NULL,
    expected_size BIGINT UNSIGNED NULL,
    owner_user_id BIGINT UNSIGNED NOT NULL,
    organization_id BIGINT UNSIGNED NULL,
    village_id BIGINT UNSIGNED NULL,
    business_type VARCHAR(64) NOT NULL,
    business_id VARCHAR(64) NULL,
    status VARCHAR(24) NOT NULL,
    expires_at DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_upload_no (upload_no),
    UNIQUE KEY uk_upload_object_key (object_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE file_metadata (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    file_no VARCHAR(64) NOT NULL,
    object_key VARCHAR(500) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    mime_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT UNSIGNED NOT NULL,
    sha256 CHAR(64) NOT NULL,
    owner_user_id BIGINT UNSIGNED NOT NULL,
    organization_id BIGINT UNSIGNED NULL,
    village_id BIGINT UNSIGNED NULL,
    business_type VARCHAR(64) NOT NULL,
    business_id VARCHAR(64) NULL,
    sensitivity VARCHAR(24) NOT NULL DEFAULT 'INTERNAL',
    scan_status VARCHAR(24) NOT NULL,
    scan_message VARCHAR(500) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_file_no (file_no),
    UNIQUE KEY uk_file_object_key (object_key),
    KEY idx_file_business (business_type, business_id),
    KEY idx_file_scope (organization_id, village_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE audit_event (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    event_no VARCHAR(64) NOT NULL,
    operator_user_id BIGINT UNSIGNED NULL,
    effective_user_id BIGINT UNSIGNED NULL,
    organization_id BIGINT UNSIGNED NULL,
    village_id BIGINT UNSIGNED NULL,
    module_code VARCHAR(64) NOT NULL,
    action_code VARCHAR(64) NOT NULL,
    object_type VARCHAR(64) NOT NULL,
    object_id VARCHAR(64) NULL,
    result VARCHAR(24) NOT NULL,
    reason VARCHAR(500) NULL,
    before_summary JSON NULL,
    after_summary JSON NULL,
    request_id VARCHAR(100) NULL,
    client_ip VARCHAR(64) NULL,
    occurred_at DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_audit_event_no (event_no),
    KEY idx_audit_scope_time (organization_id, village_id, occurred_at),
    KEY idx_audit_object (object_type, object_id),
    KEY idx_audit_operator_time (operator_user_id, occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE idempotency_record (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    scope VARCHAR(64) NOT NULL,
    principal_id BIGINT UNSIGNED NULL,
    command_type VARCHAR(100) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL,
    response_code VARCHAR(64) NULL,
    response_body JSON NULL,
    expires_at DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_idempotency (scope, principal_id, command_type, idempotency_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
