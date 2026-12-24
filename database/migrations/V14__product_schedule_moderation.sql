ALTER TABLE product ADD COLUMN scheduled_on_at DATETIME(3) NULL;
ALTER TABLE product ADD COLUMN scheduled_off_at DATETIME(3) NULL;
ALTER TABLE product ADD COLUMN scheduled_by BIGINT UNSIGNED NULL;
ALTER TABLE product ADD COLUMN moderation_reason VARCHAR(500) NULL;
ALTER TABLE product ADD COLUMN moderated_by BIGINT UNSIGNED NULL;
ALTER TABLE product ADD COLUMN moderated_at DATETIME(3) NULL;

CREATE INDEX idx_product_schedule_on ON product(status, scheduled_on_at);
CREATE INDEX idx_product_schedule_off ON product(status, scheduled_off_at);

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES ('product:moderation:review', '审核疑似违规商品', 'PRODUCT', 'REVIEW');
