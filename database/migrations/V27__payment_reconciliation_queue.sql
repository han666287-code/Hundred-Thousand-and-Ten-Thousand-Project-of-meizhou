CREATE TABLE payment_reconciliation_batch (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    batch_no VARCHAR(64) NOT NULL,
    batch_type VARCHAR(24) NOT NULL,
    business_date DATE NOT NULL,
    channel VARCHAR(32) NOT NULL,
    merchant_config_no VARCHAR(64) NULL,
    source_type VARCHAR(32) NOT NULL,
    run_key CHAR(64) NOT NULL,
    source_digest CHAR(64) NOT NULL,
    platform_digest CHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL,
    channel_payment_count INT UNSIGNED NOT NULL DEFAULT 0,
    platform_payment_count INT UNSIGNED NOT NULL DEFAULT 0,
    matched_payment_count INT UNSIGNED NOT NULL DEFAULT 0,
    channel_refund_count INT UNSIGNED NOT NULL DEFAULT 0,
    platform_refund_count INT UNSIGNED NOT NULL DEFAULT 0,
    matched_refund_count INT UNSIGNED NOT NULL DEFAULT 0,
    discrepancy_count INT UNSIGNED NOT NULL DEFAULT 0,
    operator_user_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    completed_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_reconciliation_batch_no (batch_no),
    UNIQUE KEY uk_reconciliation_run_key (run_key),
    KEY idx_reconciliation_batch_date (
        business_date, channel, merchant_config_no, created_at
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE payment_reconciliation (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    item_no VARCHAR(64) NOT NULL,
    batch_id BIGINT UNSIGNED NOT NULL,
    item_key CHAR(64) NOT NULL,
    reconciliation_type VARCHAR(24) NOT NULL,
    business_no VARCHAR(64) NOT NULL,
    channel_record_no VARCHAR(128) NULL,
    platform_record_no VARCHAR(128) NULL,
    channel_amount DECIMAL(12,2) NULL,
    platform_amount DECIMAL(12,2) NULL,
    channel_status VARCHAR(24) NULL,
    platform_status VARCHAR(24) NULL,
    difference_type VARCHAR(48) NOT NULL,
    difference_summary VARCHAR(1000) NOT NULL,
    status VARCHAR(24) NOT NULL,
    resolution VARCHAR(1000) NULL,
    resolved_by BIGINT UNSIGNED NULL,
    resolved_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_reconciliation_item_no (item_no),
    UNIQUE KEY uk_reconciliation_batch_item (batch_id, item_key),
    KEY idx_reconciliation_queue (status, reconciliation_type, created_at),
    CONSTRAINT fk_reconciliation_batch
        FOREIGN KEY (batch_id) REFERENCES payment_reconciliation_batch (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('payment:reconciliation:read', '查看支付退款对账', 'PAYMENT', 'READ'),
    ('payment:reconciliation:run', '执行支付退款对账', 'PAYMENT', 'RUN'),
    ('payment:reconciliation:resolve', '处理支付退款对账差异', 'PAYMENT', 'RESOLVE');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN (
      'payment:reconciliation:read',
      'payment:reconciliation:run',
      'payment:reconciliation:resolve'
  )
WHERE role.role_code = 'PLATFORM_ADMIN';
