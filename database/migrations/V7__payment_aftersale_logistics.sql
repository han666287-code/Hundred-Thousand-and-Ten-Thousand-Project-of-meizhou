CREATE TABLE payment_plan (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    payment_plan_no VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    status VARCHAR(24) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_plan_no (payment_plan_no),
    UNIQUE KEY uk_payment_plan_idem (user_id, idempotency_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE payment_transaction (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    transaction_no VARCHAR(64) NOT NULL,
    payment_plan_no VARCHAR(64) NOT NULL,
    channel_transaction_no VARCHAR(128) NULL,
    amount DECIMAL(12,2) NOT NULL,
    status VARCHAR(24) NOT NULL,
    callback_payload VARCHAR(2000) NULL,
    paid_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_transaction_no (transaction_no),
    UNIQUE KEY uk_channel_transaction (channel_transaction_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE refund_order (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    refund_no VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    payment_plan_no VARCHAR(64) NOT NULL,
    aftersale_no VARCHAR(64) NULL,
    amount DECIMAL(12,2) NOT NULL,
    status VARCHAR(24) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_refund_no (refund_no),
    UNIQUE KEY uk_refund_idem (idempotency_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE aftersale_case (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    aftersale_no VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    order_item_id BIGINT UNSIGNED NOT NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    aftersale_type VARCHAR(32) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(24) NOT NULL,
    user_confirmed TINYINT(1) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_aftersale_no (aftersale_no),
    KEY idx_aftersale_village (village_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE shipment_package (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    package_no VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    carrier_code VARCHAR(64) NOT NULL,
    tracking_no VARCHAR(128) NOT NULL,
    status VARCHAR(24) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_package_no (package_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE logistics_tracking (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    package_no VARCHAR(64) NOT NULL,
    tracking_status VARCHAR(64) NOT NULL,
    tracking_summary VARCHAR(1000) NULL,
    queried_at DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_tracking_package (package_no, queried_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
