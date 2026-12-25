ALTER TABLE sales_order ADD COLUMN commission_rule_version_id BIGINT UNSIGNED NULL;
ALTER TABLE sales_order ADD COLUMN commission_rate DECIMAL(9,8) NULL;

CREATE TABLE commission_rule (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    rule_code VARCHAR(64) NOT NULL,
    rule_name VARCHAR(150) NOT NULL,
    scope_type VARCHAR(24) NOT NULL,
    scope_id BIGINT UNSIGNED NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_commission_rule_code (rule_code),
    UNIQUE KEY uk_commission_rule_scope (scope_type, scope_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE commission_rule_version (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    rule_id BIGINT UNSIGNED NOT NULL,
    version_no INT UNSIGNED NOT NULL,
    rate DECIMAL(9,8) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    effective_from DATETIME(3) NOT NULL,
    effective_to DATETIME(3) NULL,
    reason VARCHAR(500) NOT NULL,
    created_by BIGINT UNSIGNED NOT NULL,
    activated_by BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    activated_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_commission_rule_version (rule_id, version_no),
    KEY idx_commission_version_active (rule_id, status, effective_from),
    CONSTRAINT fk_commission_version_rule
        FOREIGN KEY (rule_id) REFERENCES commission_rule (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE commission_accrual (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    accrual_no VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    rule_version_id BIGINT UNSIGNED NULL,
    commission_rate DECIMAL(9,8) NULL,
    product_wechat_amount DECIMAL(12,2) NOT NULL,
    product_virtual_amount DECIMAL(12,2) NOT NULL,
    commission_base DECIMAL(12,2) NOT NULL,
    accrued_amount DECIMAL(20,10) NULL,
    status VARCHAR(32) NOT NULL,
    rounding_status VARCHAR(24) NOT NULL DEFAULT 'UNROUNDED',
    settlement_status VARCHAR(24) NOT NULL DEFAULT 'NOT_SETTLED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_commission_accrual_no (accrual_no),
    UNIQUE KEY uk_commission_accrual_order (order_no),
    KEY idx_commission_accrual_village (village_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE commission_adjustment (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    adjustment_no VARCHAR(64) NOT NULL,
    accrual_id BIGINT UNSIGNED NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    refund_no VARCHAR(64) NOT NULL,
    adjustment_type VARCHAR(32) NOT NULL,
    refund_amount DECIMAL(12,2) NOT NULL,
    base_reduction DECIMAL(12,2) NULL,
    adjustment_amount DECIMAL(20,10) NULL,
    reason VARCHAR(500) NULL,
    status VARCHAR(32) NOT NULL,
    confirmed_by BIGINT UNSIGNED NULL,
    confirm_reason VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    confirmed_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_commission_adjustment_no (adjustment_no),
    UNIQUE KEY uk_commission_refund_adjustment (
        order_no, refund_no, adjustment_type
    ),
    KEY idx_commission_adjustment_status (status, created_at),
    CONSTRAINT fk_commission_adjustment_accrual
        FOREIGN KEY (accrual_id) REFERENCES commission_accrual (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('finance:commission:read', '查看佣金规则与计提', 'FINANCE', 'READ'),
    ('finance:commission:manage', '管理佣金规则版本', 'FINANCE', 'MANAGE'),
    ('finance:commission:adjust', '确认佣金退款调整', 'FINANCE', 'ADJUST');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN (
      'finance:commission:read',
      'finance:commission:manage',
      'finance:commission:adjust'
  )
WHERE role.role_code = 'PLATFORM_ADMIN';
