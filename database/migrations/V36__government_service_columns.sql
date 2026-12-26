CREATE TABLE government_service_column (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    column_no VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL,
    summary VARCHAR(1000) NULL,
    access_type VARCHAR(32) NOT NULL,
    information MEDIUMTEXT NULL,
    external_url VARCHAR(1000) NULL,
    jump_notice VARCHAR(1000) NULL,
    source_name VARCHAR(200) NOT NULL,
    responsible_subject VARCHAR(200) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DISABLED',
    sort_order INT NOT NULL DEFAULT 0,
    created_by BIGINT UNSIGNED NOT NULL,
    updated_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_government_column_no (column_no),
    KEY idx_government_column_public (status, sort_order, id),
    KEY idx_government_column_admin (status, updated_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('government:read', '查看政务栏目配置', 'GOVERNMENT', 'READ'),
    ('government:manage', '维护政务栏目配置', 'GOVERNMENT', 'MANAGE');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN ('government:read', 'government:manage')
WHERE role.role_code = 'PLATFORM_ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
