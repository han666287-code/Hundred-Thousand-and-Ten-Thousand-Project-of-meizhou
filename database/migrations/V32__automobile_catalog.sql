CREATE TABLE automobile_brand (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    brand_no VARCHAR(64) NOT NULL,
    brand_name VARCHAR(100) NOT NULL,
    brand_group VARCHAR(24) NOT NULL DEFAULT 'GAC',
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_brand_no (brand_no),
    UNIQUE KEY uk_automobile_brand_name (brand_name),
    KEY idx_automobile_brand_list (status, sort_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_model (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    model_no VARCHAR(64) NOT NULL,
    brand_id BIGINT UNSIGNED NOT NULL,
    category_code VARCHAR(32) NOT NULL,
    model_name VARCHAR(200) NOT NULL,
    summary VARCHAR(500) NULL,
    description MEDIUMTEXT NULL,
    parameters_json MEDIUMTEXT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    sort_order INT NOT NULL DEFAULT 0,
    created_by BIGINT UNSIGNED NOT NULL,
    published_at DATETIME(3) NULL,
    off_shelf_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_model_no (model_no),
    UNIQUE KEY uk_automobile_model_name (brand_id, model_name),
    KEY idx_automobile_model_list (status, brand_id, category_code, sort_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_model_image (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    model_id BIGINT UNSIGNED NOT NULL,
    file_no VARCHAR(64) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_model_image (model_id, file_no),
    KEY idx_automobile_model_image_list (model_id, sort_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_model_color (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    model_id BIGINT UNSIGNED NOT NULL,
    color_name VARCHAR(100) NOT NULL,
    color_hex VARCHAR(16) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_model_color (model_id, color_name),
    KEY idx_automobile_model_color_list (model_id, sort_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_model_version (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    model_id BIGINT UNSIGNED NOT NULL,
    version_name VARCHAR(150) NOT NULL,
    version_year INT UNSIGNED NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_model_version (model_id, version_name),
    KEY idx_automobile_model_version_list (model_id, sort_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_price_source (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    model_id BIGINT UNSIGNED NOT NULL,
    price_type VARCHAR(24) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    source_name VARCHAR(200) NOT NULL,
    source_reference VARCHAR(500) NULL,
    quoted_at DATETIME(3) NOT NULL,
    recorded_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_automobile_price_latest (model_id, price_type, quoted_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('automobile:read', '查看广汽汽车资料', 'AUTOMOBILE', 'READ'),
    ('automobile:manage', '维护广汽汽车资料', 'AUTOMOBILE', 'MANAGE');

INSERT INTO org_role(role_code, role_name, status)
SELECT 'GAC_ADMIN', '广汽管理员', 'ACTIVE'
WHERE NOT EXISTS (
    SELECT 1 FROM org_role WHERE role_code = 'GAC_ADMIN'
);

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN (
      'gac:access',
      'automobile:read',
      'automobile:manage'
  )
WHERE role.role_code = 'GAC_ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code = 'automobile:read'
WHERE role.role_code = 'PLATFORM_ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
