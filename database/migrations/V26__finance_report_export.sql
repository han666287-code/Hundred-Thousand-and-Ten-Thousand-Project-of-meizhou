CREATE TABLE finance_export_task (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    export_no VARCHAR(64) NOT NULL,
    operator_user_id BIGINT UNSIGNED NOT NULL,
    scope_type VARCHAR(24) NOT NULL,
    requested_village_id BIGINT UNSIGNED NULL,
    effective_scope VARCHAR(1000) NOT NULL,
    from_inclusive DATETIME(3) NOT NULL,
    to_exclusive DATETIME(3) NOT NULL,
    query_version VARCHAR(32) NOT NULL,
    query_digest CHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL,
    row_count INT UNSIGNED NOT NULL DEFAULT 0,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT UNSIGNED NOT NULL,
    file_sha256 CHAR(64) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    completed_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_finance_export_no (export_no),
    KEY idx_finance_export_operator (operator_user_id, created_at),
    KEY idx_finance_export_scope (scope_type, requested_village_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('finance:report:read', '查看财务事实报表', 'FINANCE', 'READ'),
    ('finance:report:export', '导出财务事实报表', 'FINANCE', 'EXPORT');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN (
      'finance:report:read',
      'finance:report:export'
  )
WHERE role.role_code = 'PLATFORM_ADMIN';
