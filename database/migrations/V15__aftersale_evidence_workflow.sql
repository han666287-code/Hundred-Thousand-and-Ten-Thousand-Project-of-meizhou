ALTER TABLE aftersale_case ADD COLUMN evidence_exempt TINYINT(1) NOT NULL DEFAULT 0;
ALTER TABLE aftersale_case ADD COLUMN evidence_exempt_reason VARCHAR(500) NULL;
ALTER TABLE aftersale_case ADD COLUMN duplicate_risk_status VARCHAR(24) NOT NULL DEFAULT 'NONE';
ALTER TABLE aftersale_case ADD COLUMN duplicate_risk_reason VARCHAR(500) NULL;
ALTER TABLE aftersale_case ADD COLUMN revoked_at DATETIME(3) NULL;
ALTER TABLE aftersale_case ADD COLUMN dispute_status VARCHAR(24) NOT NULL DEFAULT 'NONE';
ALTER TABLE aftersale_case ADD COLUMN dispute_reason VARCHAR(1000) NULL;
ALTER TABLE aftersale_case ADD COLUMN disputed_at DATETIME(3) NULL;

CREATE TABLE aftersale_evidence (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    evidence_no VARCHAR(64) NOT NULL,
    aftersale_no VARCHAR(64) NOT NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    file_no VARCHAR(64) NOT NULL,
    evidence_type VARCHAR(24) NOT NULL,
    source_type VARCHAR(24) NOT NULL,
    uploader_user_id BIGINT UNSIGNED NOT NULL,
    sha256 CHAR(64) NOT NULL,
    duplicate_status VARCHAR(24) NOT NULL DEFAULT 'NONE',
    matched_evidence_no VARCHAR(64) NULL,
    note VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_aftersale_evidence_no (evidence_no),
    UNIQUE KEY uk_aftersale_evidence_file (aftersale_no, file_no),
    KEY idx_aftersale_evidence_case (aftersale_no, created_at),
    KEY idx_aftersale_evidence_sha (sha256, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE aftersale_action (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    action_no VARCHAR(64) NOT NULL,
    aftersale_no VARCHAR(64) NOT NULL,
    village_id BIGINT UNSIGNED NOT NULL,
    actor_user_id BIGINT UNSIGNED NOT NULL,
    action_type VARCHAR(32) NOT NULL,
    from_status VARCHAR(24) NULL,
    to_status VARCHAR(24) NULL,
    reason VARCHAR(1000) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_aftersale_action_no (action_no),
    KEY idx_aftersale_action_case (aftersale_no, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
