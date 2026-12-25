ALTER TABLE aftersale_case ADD COLUMN problem_level VARCHAR(32) NULL;
ALTER TABLE aftersale_case ADD COLUMN resolution_type VARCHAR(32) NULL;
ALTER TABLE aftersale_case ADD COLUMN resolution_summary VARCHAR(1000) NULL;
ALTER TABLE aftersale_case ADD COLUMN compensation_amount DECIMAL(12,2) NULL;
ALTER TABLE aftersale_case ADD COLUMN compensation_basis VARCHAR(1000) NULL;
ALTER TABLE aftersale_case ADD COLUMN negotiated_result VARCHAR(500) NULL;
ALTER TABLE aftersale_case ADD COLUMN operator_user_id BIGINT UNSIGNED NULL;
ALTER TABLE aftersale_case ADD COLUMN completed_at DATETIME(3) NULL;
ALTER TABLE aftersale_case ADD COLUMN confirmed_at DATETIME(3) NULL;

CREATE TABLE aftersale_outbound (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    outbound_no VARCHAR(64) NOT NULL,
    aftersale_no VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    product_id BIGINT UNSIGNED NOT NULL,
    outbound_type VARCHAR(32) NOT NULL,
    quantity INT UNSIGNED NOT NULL,
    operator_user_id BIGINT UNSIGNED NOT NULL,
    remark VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_aftersale_outbound_no (outbound_no),
    UNIQUE KEY uk_aftersale_outbound_once (aftersale_no, outbound_type),
    KEY idx_aftersale_outbound_aftersale (aftersale_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
