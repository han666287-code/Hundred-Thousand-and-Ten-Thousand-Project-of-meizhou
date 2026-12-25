UPDATE sys_config SET scope_id = 0 WHERE scope_type = 'PLATFORM' AND scope_id IS NULL;

ALTER TABLE sales_order ADD COLUMN freight_rule_version VARCHAR(100) NULL;
ALTER TABLE sales_order ADD COLUMN receiver_province VARCHAR(50) NULL;
ALTER TABLE sales_order ADD COLUMN receiver_city VARCHAR(50) NULL;
ALTER TABLE sales_order ADD COLUMN receiver_district VARCHAR(50) NULL;
