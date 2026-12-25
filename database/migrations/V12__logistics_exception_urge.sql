CREATE TABLE logistics_exception (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    exception_no VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    package_no VARCHAR(64) NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    exception_type VARCHAR(64) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    reported_by BIGINT UNSIGNED NOT NULL,
    handled_by BIGINT UNSIGNED NULL,
    handling_note VARCHAR(1000) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    resolved_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_logistics_exception_no (exception_no),
    KEY idx_logistics_exception_village (village_id, status, created_at),
    KEY idx_logistics_exception_order (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE logistics_urge (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    urge_no VARCHAR(64) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    package_no VARCHAR(64) NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    logistics_status VARCHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    handled_by BIGINT UNSIGNED NULL,
    handling_note VARCHAR(1000) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    handled_at DATETIME(3) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_logistics_urge_no (urge_no),
    KEY idx_logistics_urge_village (village_id, status, created_at),
    KEY idx_logistics_urge_order (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
