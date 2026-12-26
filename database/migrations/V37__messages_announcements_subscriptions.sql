CREATE TABLE announcement (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    announcement_no VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL,
    summary VARCHAR(1000) NULL,
    content MEDIUMTEXT NOT NULL,
    publisher_type VARCHAR(32) NOT NULL,
    publisher_name VARCHAR(150) NOT NULL,
    target_scope VARCHAR(32) NOT NULL,
    target_village_id BIGINT UNSIGNED NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    created_by BIGINT UNSIGNED NOT NULL,
    updated_by BIGINT UNSIGNED NOT NULL,
    published_at DATETIME(3) NULL,
    off_shelf_at DATETIME(3) NULL,
    off_shelf_by_user_id BIGINT UNSIGNED NULL,
    off_shelf_reason VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_announcement_no (announcement_no),
    KEY idx_announcement_public (status, target_scope, target_village_id, published_at, id),
    KEY idx_announcement_publisher (publisher_type, created_by, updated_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE announcement_read (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    announcement_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    read_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_announcement_read_user (announcement_id, user_id),
    KEY idx_announcement_read_user (user_id, read_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE user_message (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    message_no VARCHAR(64) NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    message_type VARCHAR(32) NOT NULL DEFAULT 'BUSINESS',
    business_type VARCHAR(64) NOT NULL,
    business_no VARCHAR(128) NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    link_path VARCHAR(500) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'UNREAD',
    read_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_message_no (message_no),
    UNIQUE KEY uk_user_message_fact (user_id, business_type, business_no),
    KEY idx_user_message_inbox (user_id, created_at, id),
    KEY idx_user_message_unread (user_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE subscription_message_delivery (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    delivery_no VARCHAR(64) NOT NULL,
    message_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    channel VARCHAR(32) NOT NULL DEFAULT 'WECHAT_SUBSCRIPTION',
    template_code VARCHAR(128) NOT NULL,
    page_path VARCHAR(500) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    attempt_count INT UNSIGNED NOT NULL DEFAULT 0,
    max_attempts INT UNSIGNED NOT NULL DEFAULT 3,
    retry_sequence INT UNSIGNED NOT NULL DEFAULT 0,
    last_error_code VARCHAR(100) NULL,
    last_error VARCHAR(500) NULL,
    sent_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_subscription_delivery_no (delivery_no),
    UNIQUE KEY uk_subscription_delivery_message (message_id, channel),
    KEY idx_subscription_delivery_queue (status, updated_at, id),
    KEY idx_subscription_delivery_user (user_id, created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('announcement:read', '查看公告管理资料', 'ANNOUNCEMENT', 'READ'),
    ('announcement:publisher:platform', '发布平台和指定村公告', 'ANNOUNCEMENT', 'PUBLISH'),
    ('announcement:publisher:village', '发布本村公告', 'ANNOUNCEMENT', 'PUBLISH'),
    ('announcement:publisher:automobile', '发布广汽公告', 'ANNOUNCEMENT', 'PUBLISH'),
    ('announcement:supervise', '监督下架公告', 'ANNOUNCEMENT', 'SUPERVISE'),
    ('message:admin:read', '查看消息投递记录', 'MESSAGE', 'READ'),
    ('message:admin:delivery:retry', '人工重试订阅消息投递', 'MESSAGE', 'RETRY');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN (
      'announcement:read',
      'announcement:publisher:platform',
      'announcement:supervise',
      'message:admin:read',
      'message:admin:delivery:retry'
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
      'announcement:read',
      'announcement:publisher:village'
  )
WHERE role.role_code = 'VILLAGE_MANAGER'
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
      'announcement:read',
      'announcement:publisher:automobile'
  )
WHERE role.role_code = 'GAC_ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
