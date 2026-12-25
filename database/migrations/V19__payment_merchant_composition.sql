CREATE TABLE payment_merchant_config (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    merchant_config_no VARCHAR(64) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    provider_mode VARCHAR(32) NOT NULL,
    service_provider_id VARCHAR(128) NOT NULL,
    merchant_id VARCHAR(128) NULL,
    sub_merchant_id VARCHAR(128) NULL,
    app_id VARCHAR(128) NOT NULL,
    legal_entity_name VARCHAR(200) NOT NULL,
    scope_type VARCHAR(24) NOT NULL,
    scope_id BIGINT UNSIGNED NOT NULL,
    credential_ref VARCHAR(255) NOT NULL,
    credential_version VARCHAR(64) NULL,
    status VARCHAR(24) NOT NULL,
    effective_from DATETIME(3) NOT NULL,
    effective_to DATETIME(3) NULL,
    version INT UNSIGNED NOT NULL,
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_merchant_config_no (merchant_config_no),
    UNIQUE KEY uk_merchant_scope_version (
        channel, scope_type, scope_id, version
    ),
    KEY idx_merchant_scope_status (scope_type, scope_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE payment_plan ADD COLUMN merchant_config_id BIGINT UNSIGNED NULL;
ALTER TABLE payment_plan ADD COLUMN merchant_config_no VARCHAR(64) NULL;
ALTER TABLE payment_plan ADD COLUMN merchant_config_version INT UNSIGNED NULL;
ALTER TABLE payment_plan ADD COLUMN composition_version INT UNSIGNED NOT NULL DEFAULT 1;
ALTER TABLE payment_plan ADD COLUMN wechat_amount DECIMAL(12,2) NOT NULL DEFAULT 0;
ALTER TABLE payment_plan ADD COLUMN virtual_currency_amount DECIMAL(12,2) NOT NULL DEFAULT 0;

UPDATE payment_plan
SET wechat_amount = amount,
    virtual_currency_amount = 0,
    merchant_config_no = CASE
        WHEN channel = 'WECHAT_SANDBOX' THEN 'SANDBOX-MERCHANT'
        ELSE merchant_config_no
    END,
    merchant_config_version = CASE
        WHEN channel = 'WECHAT_SANDBOX' THEN 1
        ELSE merchant_config_version
    END;

CREATE TABLE payment_plan_component (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    payment_plan_no VARCHAR(64) NOT NULL,
    component_no INT UNSIGNED NOT NULL,
    channel_type VARCHAR(32) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    account_ref VARCHAR(128) NULL,
    merchant_config_id BIGINT UNSIGNED NULL,
    merchant_config_no VARCHAR(64) NULL,
    status VARCHAR(24) NOT NULL,
    external_transaction_no VARCHAR(128) NULL,
    result_summary VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_plan_component_no (payment_plan_no, component_no),
    UNIQUE KEY uk_plan_component_channel (payment_plan_no, channel_type),
    KEY idx_component_status (status, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO payment_plan_component(
    payment_plan_no, component_no, channel_type, amount,
    merchant_config_no, status, result_summary
)
SELECT payment_plan_no,
       1,
       'WECHAT',
       wechat_amount,
       merchant_config_no,
       CASE
           WHEN status = 'PAID' THEN 'SUCCESS'
           WHEN status = 'CLOSED' THEN 'CLOSED'
           ELSE 'PENDING'
       END,
       'V19 迁移回填'
FROM payment_plan;

ALTER TABLE payment_transaction ADD COLUMN component_no INT UNSIGNED NULL;
ALTER TABLE payment_transaction ADD COLUMN channel VARCHAR(32) NOT NULL DEFAULT 'WECHAT';
ALTER TABLE payment_transaction ADD COLUMN merchant_config_no VARCHAR(64) NULL;

UPDATE payment_transaction SET component_no = 1;
UPDATE payment_transaction
SET merchant_config_no = 'SANDBOX-MERCHANT'
WHERE payment_plan_no IN (
    SELECT payment_plan_no FROM payment_plan WHERE merchant_config_no = 'SANDBOX-MERCHANT'
);
