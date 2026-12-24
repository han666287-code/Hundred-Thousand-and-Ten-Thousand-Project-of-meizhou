ALTER TABLE product_review ADD COLUMN village_id BIGINT UNSIGNED NULL;
ALTER TABLE product_review ADD COLUMN published_at DATETIME(3) NULL;
ALTER TABLE product_review ADD COLUMN moderated_by BIGINT UNSIGNED NULL;
ALTER TABLE product_review ADD COLUMN moderated_at DATETIME(3) NULL;
ALTER TABLE product_review ADD COLUMN moderation_reason VARCHAR(500) NULL;
ALTER TABLE product_review ADD COLUMN deleted_at DATETIME(3) NULL;
ALTER TABLE product_review ADD COLUMN deleted_by BIGINT UNSIGNED NULL;

CREATE TABLE product_review_image (
    review_id BIGINT UNSIGNED NOT NULL,
    file_no VARCHAR(64) NOT NULL,
    sort_order INT UNSIGNED NOT NULL,
    PRIMARY KEY (review_id, file_no),
    KEY idx_review_image_review (review_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE product_review_audit (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    review_id BIGINT UNSIGNED NOT NULL,
    action_code VARCHAR(32) NOT NULL,
    content_snapshot VARCHAR(2000) NULL,
    rating_snapshot TINYINT UNSIGNED NULL,
    image_snapshot VARCHAR(1000) NULL,
    operator_user_id BIGINT UNSIGNED NOT NULL,
    reason VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_review_audit_review (review_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES ('review:manage', '管理评价', 'REVIEW', 'MANAGE');
