CREATE TABLE async_task (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    task_no VARCHAR(64) NOT NULL,
    task_type VARCHAR(100) NOT NULL,
    business_no VARCHAR(128) NOT NULL,
    organization_id BIGINT UNSIGNED NULL,
    village_id BIGINT UNSIGNED NULL,
    payload_json MEDIUMTEXT NULL,
    priority INT NOT NULL DEFAULT 100,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    max_attempts INT NOT NULL DEFAULT 3,
    attempt_count INT NOT NULL DEFAULT 0,
    next_run_at DATETIME(3) NOT NULL,
    lease_worker VARCHAR(100) NULL,
    lease_token VARCHAR(64) NULL,
    lease_expires_at DATETIME(3) NULL,
    error_type VARCHAR(64) NULL,
    last_error VARCHAR(1000) NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    created_by BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    started_at DATETIME(3) NULL,
    completed_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_async_task_no (task_no),
    UNIQUE KEY uk_async_task_business (task_type, business_no),
    UNIQUE KEY uk_async_task_idempotency (task_type, idempotency_key),
    KEY idx_async_task_claim (status, next_run_at, priority, id),
    KEY idx_async_task_lease (status, lease_worker, lease_expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE async_task_attempt (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    task_id BIGINT UNSIGNED NOT NULL,
    attempt_no INT NOT NULL,
    worker_id VARCHAR(100) NOT NULL,
    lease_token VARCHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'RUNNING',
    error_type VARCHAR(64) NULL,
    error_message VARCHAR(1000) NULL,
    started_at DATETIME(3) NOT NULL,
    finished_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_async_task_attempt (task_id, attempt_no),
    KEY idx_async_task_attempt_worker (worker_id, status),
    CONSTRAINT fk_async_task_attempt_task
        FOREIGN KEY (task_id) REFERENCES async_task (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE payment_reconciliation_batch
    MODIFY COLUMN operator_user_id BIGINT UNSIGNED NULL;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('async:task:read', '查看后台任务', 'ASYNC_TASK', 'READ'),
    ('async:task:manage', '人工重试后台任务', 'ASYNC_TASK', 'MANAGE');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN ('async:task:read', 'async:task:manage')
WHERE role.role_code = 'PLATFORM_ADMIN';
