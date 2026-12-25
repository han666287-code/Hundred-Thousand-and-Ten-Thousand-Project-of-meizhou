CREATE TABLE teacher_wallet_account (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    account_no VARCHAR(64) NOT NULL,
    teacher_id BIGINT UNSIGNED NOT NULL,
    organization_id BIGINT UNSIGNED NOT NULL,
    currency_code VARCHAR(32) NOT NULL DEFAULT 'VIRTUAL_CNY',
    available_balance DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    frozen_balance DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    version INT UNSIGNED NOT NULL DEFAULT 1,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_wallet_account_no (account_no),
    UNIQUE KEY uk_wallet_teacher (teacher_id),
    KEY idx_wallet_organization (organization_id, status),
    CONSTRAINT chk_wallet_balance_nonnegative
        CHECK (available_balance >= 0 AND frozen_balance >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE teacher_wallet_ledger (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    ledger_no VARCHAR(64) NOT NULL,
    account_id BIGINT UNSIGNED NOT NULL,
    teacher_id BIGINT UNSIGNED NOT NULL,
    organization_id BIGINT UNSIGNED NOT NULL,
    business_type VARCHAR(32) NOT NULL,
    business_no VARCHAR(100) NOT NULL,
    entry_type VARCHAR(24) NOT NULL,
    delta_available DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    delta_frozen DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    available_before DECIMAL(12,2) NOT NULL,
    available_after DECIMAL(12,2) NOT NULL,
    frozen_before DECIMAL(12,2) NOT NULL,
    frozen_after DECIMAL(12,2) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    operator_user_id BIGINT UNSIGNED NULL,
    occurred_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_wallet_ledger_no (ledger_no),
    UNIQUE KEY uk_wallet_business_entry (
        account_id, business_type, business_no, entry_type
    ),
    KEY idx_wallet_ledger_teacher (teacher_id, occurred_at),
    KEY idx_wallet_ledger_business (business_type, business_no),
    CONSTRAINT fk_wallet_ledger_account
        FOREIGN KEY (account_id) REFERENCES teacher_wallet_account (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES ('teacher:wallet:read', '查看教师虚拟币账户与账本', 'TEACHER_WALLET', 'READ');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code = 'teacher:wallet:read'
WHERE role.role_code = 'PLATFORM_ADMIN';
