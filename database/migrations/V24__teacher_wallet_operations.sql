CREATE TABLE teacher_wallet_issue_batch (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    batch_no VARCHAR(64) NOT NULL,
    organization_id BIGINT UNSIGNED NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    request_digest CHAR(64) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(32) NOT NULL,
    total_rows INT UNSIGNED NOT NULL,
    valid_rows INT UNSIGNED NOT NULL,
    invalid_rows INT UNSIGNED NOT NULL,
    success_rows INT UNSIGNED NOT NULL DEFAULT 0,
    failed_rows INT UNSIGNED NOT NULL DEFAULT 0,
    created_by BIGINT UNSIGNED NOT NULL,
    confirmed_by BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    confirmed_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_wallet_issue_batch_no (batch_no),
    UNIQUE KEY uk_wallet_issue_idempotency (idempotency_key),
    KEY idx_wallet_issue_org (organization_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE teacher_wallet_issue_item (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    batch_id BIGINT UNSIGNED NOT NULL,
    row_no INT UNSIGNED NOT NULL,
    teacher_id BIGINT UNSIGNED NULL,
    amount DECIMAL(12,2) NULL,
    validation_status VARCHAR(24) NOT NULL,
    validation_code VARCHAR(64) NULL,
    validation_message VARCHAR(500) NULL,
    result_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    ledger_no VARCHAR(64) NULL,
    failure_reason VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_wallet_issue_item_row (batch_id, row_no),
    KEY idx_wallet_issue_item_result (batch_id, result_status),
    CONSTRAINT fk_wallet_issue_item_batch
        FOREIGN KEY (batch_id) REFERENCES teacher_wallet_issue_batch (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE teacher_wallet_transfer (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    transfer_no VARCHAR(64) NOT NULL,
    migration_no VARCHAR(100) NOT NULL,
    source_teacher_id BIGINT UNSIGNED NOT NULL,
    target_teacher_id BIGINT UNSIGNED NOT NULL,
    organization_id BIGINT UNSIGNED NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(24) NOT NULL,
    out_ledger_no VARCHAR(64) NOT NULL,
    in_ledger_no VARCHAR(64) NOT NULL,
    operated_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_wallet_transfer_no (transfer_no),
    UNIQUE KEY uk_wallet_migration_no (migration_no),
    KEY idx_wallet_transfer_source (source_teacher_id, created_at),
    KEY idx_wallet_transfer_target (target_teacher_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE teacher_wallet_correction (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    correction_no VARCHAR(64) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    request_digest CHAR(64) NOT NULL,
    teacher_id BIGINT UNSIGNED NOT NULL,
    organization_id BIGINT UNSIGNED NOT NULL,
    direction VARCHAR(16) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(24) NOT NULL,
    requested_by BIGINT UNSIGNED NOT NULL,
    reviewed_by BIGINT UNSIGNED NULL,
    review_reason VARCHAR(500) NULL,
    ledger_no VARCHAR(64) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    reviewed_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_wallet_correction_no (correction_no),
    UNIQUE KEY uk_wallet_correction_idempotency (idempotency_key),
    KEY idx_wallet_correction_teacher (teacher_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE teacher_wallet_exception (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    exception_no VARCHAR(64) NOT NULL,
    business_type VARCHAR(32) NOT NULL,
    business_no VARCHAR(100) NOT NULL,
    organization_id BIGINT UNSIGNED NOT NULL,
    teacher_id BIGINT UNSIGNED NULL,
    amount DECIMAL(12,2) NULL,
    exception_code VARCHAR(64) NOT NULL,
    message VARCHAR(500) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    resolution VARCHAR(500) NULL,
    resolved_by BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    resolved_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_wallet_exception_no (exception_no),
    UNIQUE KEY uk_wallet_exception_business (
        business_type, business_no, exception_code
    ),
    KEY idx_wallet_exception_org_status (organization_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('teacher:wallet:issue:request', '预览教师虚拟币发放批次', 'TEACHER_WALLET', 'ISSUE_REQUEST'),
    ('teacher:wallet:issue:confirm', '确认教师虚拟币发放批次', 'TEACHER_WALLET', 'ISSUE_CONFIRM'),
    ('teacher:wallet:migrate', '执行教师虚拟币账号迁移', 'TEACHER_WALLET', 'MIGRATE'),
    ('teacher:wallet:correct:request', '发起虚拟币人工纠正', 'TEACHER_WALLET', 'CORRECTION_REQUEST'),
    ('teacher:wallet:correct:approve', '审批虚拟币人工纠正', 'TEACHER_WALLET', 'CORRECTION_APPROVE'),
    ('teacher:wallet:report:read', '查询教师虚拟币报表', 'TEACHER_WALLET', 'REPORT');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN (
      'teacher:wallet:issue:request',
      'teacher:wallet:issue:confirm',
      'teacher:wallet:migrate',
      'teacher:wallet:correct:request',
      'teacher:wallet:correct:approve',
      'teacher:wallet:report:read'
  )
WHERE role.role_code = 'PLATFORM_ADMIN';
