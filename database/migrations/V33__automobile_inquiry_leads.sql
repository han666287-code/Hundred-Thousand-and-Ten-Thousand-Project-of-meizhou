CREATE TABLE automobile_lead (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    lead_no VARCHAR(64) NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    contact_name VARCHAR(100) NOT NULL,
    mobile_encrypted VARBINARY(512) NOT NULL,
    mobile_hash CHAR(64) NOT NULL,
    mobile_last4 CHAR(4) NOT NULL,
    assigned_user_id BIGINT UNSIGNED NULL,
    assigned_by BIGINT UNSIGNED NULL,
    assigned_at DATETIME(3) NULL,
    last_follow_up_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_lead_no (lead_no),
    UNIQUE KEY uk_automobile_lead_user (user_id),
    KEY idx_automobile_lead_assign (assigned_user_id, updated_at),
    KEY idx_automobile_lead_mobile_hash (mobile_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_consultation (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    consultation_no VARCHAR(64) NOT NULL,
    lead_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    model_id BIGINT UNSIGNED NULL,
    model_name_snapshot VARCHAR(200) NULL,
    brand_name_snapshot VARCHAR(100) NULL,
    contact_name VARCHAR(100) NOT NULL,
    mobile_encrypted VARBINARY(512) NOT NULL,
    mobile_hash CHAR(64) NOT NULL,
    mobile_last4 CHAR(4) NOT NULL,
    content VARCHAR(2000) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_consultation_no (consultation_no),
    KEY idx_automobile_consultation_lead (lead_id, created_at),
    KEY idx_automobile_consultation_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_test_drive (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    test_drive_no VARCHAR(64) NOT NULL,
    lead_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    model_id BIGINT UNSIGNED NOT NULL,
    model_name_snapshot VARCHAR(200) NOT NULL,
    brand_name_snapshot VARCHAR(100) NOT NULL,
    contact_name VARCHAR(100) NOT NULL,
    mobile_encrypted VARBINARY(512) NOT NULL,
    mobile_hash CHAR(64) NOT NULL,
    mobile_last4 CHAR(4) NOT NULL,
    preferred_time_slot VARCHAR(200) NOT NULL,
    note VARCHAR(500) NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'REQUESTED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_test_drive_no (test_drive_no),
    KEY idx_automobile_test_drive_lead (lead_id, created_at),
    KEY idx_automobile_test_drive_model (model_id, created_at),
    KEY idx_automobile_test_drive_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_lead_follow_up (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    follow_up_no VARCHAR(64) NOT NULL,
    lead_id BIGINT UNSIGNED NOT NULL,
    operator_user_id BIGINT UNSIGNED NOT NULL,
    content VARCHAR(1000) NOT NULL,
    next_follow_up_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_follow_up_no (follow_up_no),
    KEY idx_automobile_follow_up_lead (lead_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE automobile_reminder_config (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    config_code VARCHAR(64) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 0,
    unfollowed_hours INT UNSIGNED NULL,
    updated_by BIGINT UNSIGNED NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_automobile_reminder_config_code (config_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO automobile_reminder_config(config_code, enabled, unfollowed_hours, updated_by)
VALUES ('GAC_LEAD_FOLLOW_UP', 0, NULL, NULL);
