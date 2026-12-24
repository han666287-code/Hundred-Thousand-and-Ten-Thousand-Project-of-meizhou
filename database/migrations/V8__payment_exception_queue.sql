CREATE TABLE payment_exception (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    exception_no VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    payment_plan_no VARCHAR(64) NULL,
    channel_transaction_no VARCHAR(128) NULL,
    exception_type VARCHAR(64) NOT NULL,
    payload VARCHAR(2000) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    resolution VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_exception_no (exception_no),
    KEY idx_payment_exception_status (status, created_at),
    KEY idx_payment_exception_order (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
