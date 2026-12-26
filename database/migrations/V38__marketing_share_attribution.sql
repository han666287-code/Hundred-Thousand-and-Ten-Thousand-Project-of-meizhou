CREATE TABLE share_link (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    share_code VARCHAR(64) NOT NULL,
    sharer_user_id BIGINT UNSIGNED NOT NULL,
    target_type VARCHAR(32) NOT NULL,
    target_id BIGINT UNSIGNED NOT NULL,
    target_no VARCHAR(64) NOT NULL,
    target_name VARCHAR(200) NOT NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    source VARCHAR(100) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    disabled_at DATETIME(3) NULL,
    disabled_by_user_id BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_share_link_code (share_code),
    KEY idx_share_link_target (target_type, target_id, status, created_at),
    KEY idx_share_link_village (village_id, status, created_at),
    KEY idx_share_link_sharer (sharer_user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE share_visit (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    visit_no VARCHAR(64) NOT NULL,
    share_link_id BIGINT UNSIGNED NOT NULL,
    share_code VARCHAR(64) NOT NULL,
    visitor_user_id BIGINT UNSIGNED NULL,
    visited_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_share_visit_no (visit_no),
    KEY idx_share_visit_link (share_link_id, visited_at, id),
    KEY idx_share_visit_visitor (visitor_user_id, visited_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE share_order_attribution (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    attribution_no VARCHAR(64) NOT NULL,
    share_link_id BIGINT UNSIGNED NOT NULL,
    share_code VARCHAR(64) NOT NULL,
    sharer_user_id BIGINT UNSIGNED NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    order_user_id BIGINT UNSIGNED NOT NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    target_type VARCHAR(32) NOT NULL,
    target_id BIGINT UNSIGNED NOT NULL,
    target_no VARCHAR(64) NOT NULL,
    source VARCHAR(100) NOT NULL,
    attributed_at DATETIME(3) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_share_attribution_no (attribution_no),
    UNIQUE KEY uk_share_attribution_order (order_no),
    KEY idx_share_attribution_link (share_link_id, attributed_at, id),
    KEY idx_share_attribution_village (village_id, attributed_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES ('share:read', '查看分享访问和订单归因', 'SHARE', 'READ');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code = 'share:read'
WHERE role.role_code IN ('PLATFORM_ADMIN', 'VILLAGE_MANAGER')
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
