CREATE TABLE sys_organization (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    organization_code VARCHAR(64) NOT NULL,
    organization_name VARCHAR(150) NOT NULL,
    organization_type VARCHAR(32) NOT NULL,
    parent_id BIGINT UNSIGNED NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_organization_code (organization_code),
    KEY idx_organization_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE org_membership (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    organization_id BIGINT UNSIGNED NOT NULL,
    membership_type VARCHAR(32) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    effective_from DATETIME(3) NOT NULL,
    effective_to DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_membership_user_org (user_id, organization_id, membership_type),
    KEY idx_membership_org (organization_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE org_role (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    organization_id BIGINT UNSIGNED NULL,
    role_code VARCHAR(64) NOT NULL,
    role_name VARCHAR(100) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE org_permission (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    permission_code VARCHAR(100) NOT NULL,
    permission_name VARCHAR(100) NOT NULL,
    resource_type VARCHAR(32) NOT NULL,
    action_type VARCHAR(32) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_permission_code (permission_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE org_role_permission (
    role_id BIGINT UNSIGNED NOT NULL,
    permission_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES org_role (id),
    CONSTRAINT fk_role_permission_permission FOREIGN KEY (permission_id) REFERENCES org_permission (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE org_user_role (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    role_id BIGINT UNSIGNED NOT NULL,
    granted_by BIGINT UNSIGNED NOT NULL,
    effective_from DATETIME(3) NOT NULL,
    effective_to DATETIME(3) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id),
    KEY idx_user_role_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE org_data_scope (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    subject_type VARCHAR(24) NOT NULL,
    subject_id BIGINT UNSIGNED NOT NULL,
    scope_type VARCHAR(24) NOT NULL,
    target_organization_id BIGINT UNSIGNED NULL,
    target_village_id BIGINT UNSIGNED NULL,
    permission_code VARCHAR(100) NULL,
    effect VARCHAR(8) NOT NULL DEFAULT 'ALLOW',
    effective_from DATETIME(3) NOT NULL,
    effective_to DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_data_scope_subject (subject_type, subject_id, effect)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE village (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    village_code VARCHAR(64) NOT NULL,
    village_name VARCHAR(100) NOT NULL,
    organization_id BIGINT UNSIGNED NULL,
    province VARCHAR(50) NULL,
    city VARCHAR(50) NULL,
    district VARCHAR(50) NULL,
    town VARCHAR(100) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING_REVIEW',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_village_code (village_code),
    KEY idx_village_org_status (organization_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE village_license (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    village_id BIGINT UNSIGNED NOT NULL,
    file_id BIGINT UNSIGNED NULL,
    review_status VARCHAR(24) NOT NULL,
    reviewed_by BIGINT UNSIGNED NULL,
    reviewed_at DATETIME(3) NULL,
    reject_reason VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_village_license_village (village_id, review_status),
    CONSTRAINT fk_village_license_village FOREIGN KEY (village_id) REFERENCES village (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE village_config (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    village_id BIGINT UNSIGNED NOT NULL,
    config_key VARCHAR(100) NOT NULL,
    config_type VARCHAR(24) NOT NULL,
    config_value TEXT NULL,
    version INT UNSIGNED NOT NULL DEFAULT 1,
    updated_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_village_config (village_id, config_key),
    CONSTRAINT fk_village_config_village FOREIGN KEY (village_id) REFERENCES village (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE village_manager_assignment (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    village_id BIGINT UNSIGNED NOT NULL,
    village_manager_assignment_no VARCHAR(64) NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    role_id BIGINT UNSIGNED NOT NULL,
    effective_from DATETIME(3) NOT NULL,
    effective_to DATETIME(3) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    changed_by BIGINT UNSIGNED NOT NULL,
    change_reason VARCHAR(500) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_village_manager_assignment_no (village_manager_assignment_no),
    KEY idx_village_manager_status (village_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('organization:read', '查看组织', 'ORGANIZATION', 'READ'),
    ('organization:manage', '管理组织', 'ORGANIZATION', 'MANAGE'),
    ('user:read', '查看用户', 'USER', 'READ'),
    ('user:manage', '管理用户', 'USER', 'MANAGE'),
    ('role:read', '查看角色', 'ROLE', 'READ'),
    ('role:manage', '管理角色', 'ROLE', 'MANAGE'),
    ('village:read', '查看村庄', 'VILLAGE', 'READ'),
    ('village:manage', '管理村庄', 'VILLAGE', 'MANAGE'),
    ('config:read', '查看配置', 'CONFIG', 'READ'),
    ('config:manage', '管理配置', 'CONFIG', 'MANAGE'),
    ('audit:read', '查看审计', 'AUDIT', 'READ'),
    ('file:manage', '管理文件', 'FILE', 'MANAGE'),
    ('file:read', '查看文件', 'FILE', 'READ'),
    ('gac:access', '进入广汽工作台', 'AUTOMOBILE', 'ACCESS'),
    ('teacher:import', '导入教师', 'TEACHER', 'IMPORT');
