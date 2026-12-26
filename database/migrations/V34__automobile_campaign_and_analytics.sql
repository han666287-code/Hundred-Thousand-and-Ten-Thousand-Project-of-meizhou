CREATE TABLE automobile_campaign (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    campaign_no VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL,
    summary VARCHAR(500) NULL,
    model_id BIGINT UNSIGNED NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    current_version_id BIGINT UNSIGNED NULL,
    created_by BIGINT UNSIGNED NOT NULL,
    published_at DATETIME(3) NULL,
    off_shelf_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_campaign_no (campaign_no),
    KEY idx_automobile_campaign_public (status, model_id, published_at, id),
    KEY idx_automobile_campaign_admin (status, updated_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_campaign_version (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    campaign_id BIGINT UNSIGNED NOT NULL,
    version_no INT UNSIGNED NOT NULL,
    rule_json MEDIUMTEXT NOT NULL,
    registration_enabled TINYINT(1) NOT NULL DEFAULT 0,
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_campaign_version (campaign_id, version_no),
    KEY idx_automobile_campaign_version_current (campaign_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_campaign_registration (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    registration_no VARCHAR(64) NOT NULL,
    campaign_id BIGINT UNSIGNED NOT NULL,
    campaign_version_id BIGINT UNSIGNED NOT NULL,
    campaign_version_no INT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    model_id BIGINT UNSIGNED NULL,
    campaign_title_snapshot VARCHAR(200) NOT NULL,
    model_name_snapshot VARCHAR(200) NULL,
    contact_name VARCHAR(100) NOT NULL,
    mobile_encrypted VARBINARY(512) NOT NULL,
    mobile_hash CHAR(64) NOT NULL,
    mobile_last4 CHAR(4) NOT NULL,
    rule_snapshot_json MEDIUMTEXT NOT NULL,
    registration_data_json MEDIUMTEXT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'SUBMITTED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_campaign_registration_no (registration_no),
    KEY idx_automobile_campaign_registration_campaign (campaign_id, created_at, id),
    KEY idx_automobile_campaign_registration_user (user_id, created_at, id),
    KEY idx_automobile_campaign_registration_model (model_id, created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_model_view (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    model_id BIGINT UNSIGNED NOT NULL,
    model_no_snapshot VARCHAR(64) NOT NULL,
    viewed_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_automobile_model_view_time (viewed_at, model_id),
    KEY idx_automobile_model_view_model (model_id, viewed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_export_task (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    export_no VARCHAR(64) NOT NULL,
    report_type VARCHAR(40) NOT NULL,
    operator_user_id BIGINT UNSIGNED NOT NULL,
    from_inclusive DATETIME(3) NOT NULL,
    to_exclusive DATETIME(3) NOT NULL,
    model_id BIGINT UNSIGNED NULL,
    metric_version VARCHAR(64) NOT NULL,
    query_summary VARCHAR(1000) NOT NULL,
    row_count INT UNSIGNED NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT UNSIGNED NOT NULL,
    file_sha256 CHAR(64) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_export_no (export_no),
    KEY idx_automobile_export_operator (operator_user_id, created_at),
    KEY idx_automobile_export_type (report_type, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES (
    'automobile:report:export',
    '导出广汽运营报表',
    'AUTOMOBILE',
    'EXPORT'
);

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code = 'automobile:report:export'
WHERE role.role_code = 'GAC_ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
