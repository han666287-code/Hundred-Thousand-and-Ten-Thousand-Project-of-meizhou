ALTER TABLE refund_order ADD COLUMN merchant_config_no VARCHAR(64) NULL;
ALTER TABLE refund_order ADD COLUMN wechat_refund_amount DECIMAL(12,2) NOT NULL DEFAULT 0;
ALTER TABLE refund_order ADD COLUMN virtual_currency_refund_amount DECIMAL(12,2) NOT NULL DEFAULT 0;
ALTER TABLE refund_order ADD COLUMN composition_version INT UNSIGNED NULL;
ALTER TABLE refund_order ADD COLUMN channel_refund_no VARCHAR(128) NULL;
ALTER TABLE refund_order ADD COLUMN failure_reason VARCHAR(500) NULL;

UPDATE refund_order
SET merchant_config_no = 'SANDBOX-MERCHANT',
    wechat_refund_amount = amount,
    virtual_currency_refund_amount = 0,
    composition_version = 1;

CREATE INDEX idx_refund_order_status ON refund_order(order_no, status);

CREATE TABLE refund_transaction (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    attempt_no VARCHAR(64) NOT NULL,
    refund_no VARCHAR(64) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    merchant_config_no VARCHAR(64) NULL,
    channel_refund_no VARCHAR(128) NULL,
    amount DECIMAL(12,2) NOT NULL,
    status VARCHAR(24) NOT NULL,
    result_message VARCHAR(500) NULL,
    requested_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    result_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_refund_attempt_no (attempt_no),
    UNIQUE KEY uk_refund_channel_no (channel, channel_refund_no),
    KEY idx_refund_attempt_refund (refund_no, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE refund_callback_record (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    callback_no VARCHAR(64) NOT NULL,
    refund_no VARCHAR(64) NOT NULL,
    channel_refund_no VARCHAR(128) NULL,
    amount DECIMAL(12,2) NULL,
    callback_status VARCHAR(24) NOT NULL,
    signature_valid TINYINT(1) NOT NULL,
    payload_digest CHAR(64) NOT NULL,
    processing_status VARCHAR(24) NOT NULL,
    result_message VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_refund_callback_no (callback_no),
    KEY idx_refund_callback_refund (refund_no, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO refund_transaction(
    attempt_no, refund_no, channel, merchant_config_no,
    channel_refund_no, amount, status, result_message, result_at
)
SELECT CONCAT('RFT-LEGACY-', refund_no),
       refund_no,
       'WECHAT',
       merchant_config_no,
       channel_refund_no,
       wechat_refund_amount,
       status,
       'V20 迁移回填',
       CASE WHEN status = 'SUCCESS' THEN updated_at ELSE NULL END
FROM refund_order;
