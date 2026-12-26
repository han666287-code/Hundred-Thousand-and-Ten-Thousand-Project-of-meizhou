CREATE TABLE tourism_category (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    category_code VARCHAR(32) NOT NULL,
    category_name VARCHAR(100) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_tourism_category_code (category_code),
    UNIQUE KEY uk_tourism_category_name (category_name),
    KEY idx_tourism_category_list (status, sort_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tourism_content (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    content_no VARCHAR(64) NOT NULL,
    scope_type VARCHAR(24) NOT NULL,
    village_id BIGINT UNSIGNED NULL,
    category_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    current_revision_id BIGINT UNSIGNED NULL,
    published_revision_id BIGINT UNSIGNED NULL,
    created_by BIGINT UNSIGNED NOT NULL,
    published_at DATETIME(3) NULL,
    off_shelf_at DATETIME(3) NULL,
    off_shelf_by_user_id BIGINT UNSIGNED NULL,
    off_shelf_source VARCHAR(24) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_tourism_content_no (content_no),
    KEY idx_tourism_content_public (status, scope_type, village_id, category_id, published_at, id),
    KEY idx_tourism_content_admin (scope_type, village_id, status, updated_at, id),
    KEY idx_tourism_content_current_revision (current_revision_id),
    KEY idx_tourism_content_published_revision (published_revision_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tourism_content_revision (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    content_id BIGINT UNSIGNED NOT NULL,
    revision_no INT UNSIGNED NOT NULL,
    title VARCHAR(200) NOT NULL,
    summary VARCHAR(1000) NULL,
    body_text MEDIUMTEXT NOT NULL,
    cover_file_no VARCHAR(64) NULL,
    source_name VARCHAR(200) NOT NULL,
    source_reference VARCHAR(500) NULL,
    source_published_at DATETIME(3) NULL,
    valid_from DATETIME(3) NULL,
    valid_until DATETIME(3) NULL,
    review_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    reviewed_by BIGINT UNSIGNED NULL,
    reviewed_at DATETIME(3) NULL,
    review_reason VARCHAR(500) NULL,
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    published_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_tourism_content_revision (content_id, revision_no),
    KEY idx_tourism_revision_review (review_status, reviewed_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tourism_review (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    review_no VARCHAR(64) NOT NULL,
    content_id BIGINT UNSIGNED NOT NULL,
    revision_id BIGINT UNSIGNED NOT NULL,
    action_code VARCHAR(40) NOT NULL,
    operator_user_id BIGINT UNSIGNED NOT NULL,
    reason VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_tourism_review_no (review_no),
    KEY idx_tourism_review_content (content_id, revision_id, created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO tourism_category(
    category_code, category_name, sort_order, status, created_by
)
VALUES
    ('ATTRACTION', '景点', 1, 'ACTIVE', 0),
    ('TRAVEL_GUIDE', '旅游攻略', 2, 'ACTIVE', 0),
    ('FOOD', '美食', 3, 'ACTIVE', 0),
    ('LODGING', '住宿', 4, 'ACTIVE', 0),
    ('FARM_EXPERIENCE', '农家乐/采摘园/农旅体验', 5, 'ACTIVE', 0),
    ('FESTIVAL_EVENT', '节庆及活动', 6, 'ACTIVE', 0);

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('tourism:read', '查看文旅内容管理资料', 'TOURISM', 'READ'),
    ('tourism:manage', '维护公共文旅内容和分类', 'TOURISM', 'MANAGE'),
    ('tourism:village:manage', '维护本村文旅内容', 'TOURISM', 'MANAGE'),
    ('tourism:review', '审核、下架和监督文旅内容', 'TOURISM', 'REVIEW');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN (
      'tourism:read',
      'tourism:manage',
      'tourism:review'
  )
WHERE role.role_code = 'PLATFORM_ADMIN'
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
  ON permission.permission_code IN (
      'tourism:read',
      'tourism:village:manage'
  )
WHERE role.role_code = 'VILLAGE_MANAGER'
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
