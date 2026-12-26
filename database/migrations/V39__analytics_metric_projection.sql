CREATE TABLE metric_definition (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    metric_code VARCHAR(64) NOT NULL,
    metric_version VARCHAR(64) NOT NULL,
    metric_name VARCHAR(150) NOT NULL,
    domain_code VARCHAR(32) NOT NULL,
    scope_type VARCHAR(24) NOT NULL,
    aggregation_type VARCHAR(16) NOT NULL,
    required_permission VARCHAR(100) NOT NULL,
    unit VARCHAR(24) NOT NULL,
    source_tables VARCHAR(500) NOT NULL,
    definition_text VARCHAR(1000) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_by BIGINT UNSIGNED NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_metric_definition_code_version (metric_code, metric_version),
    KEY idx_metric_definition_domain (domain_code, status, metric_code),
    KEY idx_metric_definition_permission (required_permission, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE analytics_projection (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    metric_code VARCHAR(64) NOT NULL,
    metric_version VARCHAR(64) NOT NULL,
    domain_code VARCHAR(32) NOT NULL,
    scope_type VARCHAR(24) NOT NULL,
    scope_id BIGINT UNSIGNED NOT NULL DEFAULT 0,
    business_date DATE NOT NULL,
    metric_value DECIMAL(20,4) NOT NULL,
    sample_count BIGINT UNSIGNED NOT NULL,
    source_max_id BIGINT UNSIGNED NULL,
    source_digest CHAR(64) NOT NULL,
    rebuilt_by BIGINT UNSIGNED NOT NULL,
    rebuilt_at DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_analytics_projection_fact (
        metric_code, metric_version, scope_type, scope_id, business_date
    ),
    KEY idx_analytics_projection_query (
        metric_version, business_date, domain_code, metric_code,
        scope_type, scope_id
    ),
    KEY idx_analytics_projection_scope (
        scope_type, scope_id, business_date, metric_code
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO metric_definition(
    metric_code, metric_version, metric_name, domain_code, scope_type,
    aggregation_type, required_permission, unit, source_tables,
    definition_text, status
) VALUES
    (
        'ORDER_CREATED_COUNT', 'CORE_FACT_V1',
        '创建订单数', 'ORDER', 'VILLAGE',
        'COUNT', 'analytics:read', 'ORDER', 'sales_order',
        '按 UTC 订单 created_at 所在业务日统计成功落库的订单记录数，不以支付或完成状态筛选。',
        'ACTIVE'
    ),
    (
        'ORDER_PAYABLE_AMOUNT', 'CORE_FACT_V1',
        '创建订单应付金额', 'ORDER', 'VILLAGE',
        'SUM', 'analytics:read', 'CNY', 'sales_order',
        '按 UTC 订单 created_at 所在业务日汇总订单 pay_amount 快照；仅订单业务事实，不构成会计收入结论。',
        'ACTIVE'
    ),
    (
        'PAYMENT_SUCCESS_TRANSACTION_COUNT', 'CORE_FACT_V1',
        '支付成功渠道交易笔数', 'PAYMENT', 'VILLAGE',
        'COUNT', 'analytics:read', 'TRANSACTION', 'payment_transaction,payment_plan',
        '按支付成功时间 paid_at 的 UTC 业务日统计状态为 SUCCESS 的支付交易记录数，关联支付计划确定村庄。',
        'ACTIVE'
    ),
    (
        'PAYMENT_SUCCESS_TRANSACTION_AMOUNT', 'CORE_FACT_V1',
        '支付成功渠道交易金额', 'PAYMENT', 'VILLAGE',
        'SUM', 'analytics:read', 'CNY', 'payment_transaction,payment_plan',
        '按支付成功时间 paid_at 的 UTC 业务日汇总状态为 SUCCESS 的支付交易金额；不替代财务实收或结算口径。',
        'ACTIVE'
    ),
    (
        'SHIPMENT_CREATED_COUNT', 'CORE_FACT_V1',
        '创建包裹数', 'LOGISTICS', 'VILLAGE',
        'COUNT', 'analytics:read', 'PACKAGE', 'shipment_package,sales_order',
        '按包裹 created_at 的 UTC 业务日统计成功创建的包裹记录数，关联订单确定村庄，不等于已签收。',
        'ACTIVE'
    ),
    (
        'AUTOMOBILE_MODEL_VIEW_COUNT', 'CORE_FACT_V1',
        '车型浏览事实数', 'AUTOMOBILE', 'GAC',
        'COUNT', 'analytics:automobile:read', 'VIEW', 'automobile_model_view',
        '按 viewed_at 的 UTC 业务日统计车型详情公开访问事实数，不按用户或设备去重。',
        'ACTIVE'
    ),
    (
        'AUTOMOBILE_CONSULTATION_COUNT', 'CORE_FACT_V1',
        '购车咨询记录数', 'AUTOMOBILE', 'GAC',
        'COUNT', 'analytics:automobile:read', 'RECORD', 'automobile_consultation',
        '按 created_at 的 UTC 业务日统计成功创建的购车咨询记录数，不代表成交。',
        'ACTIVE'
    ),
    (
        'AUTOMOBILE_TEST_DRIVE_REQUEST_COUNT', 'CORE_FACT_V1',
        '试驾意向记录数', 'AUTOMOBILE', 'GAC',
        'COUNT', 'analytics:automobile:read', 'RECORD', 'automobile_test_drive',
        '按 created_at 的 UTC 业务日统计状态为 REQUESTED 的试驾意向记录数，不代表预约已确认。',
        'ACTIVE'
    ),
    (
        'BUSINESS_MESSAGE_CREATED_COUNT', 'CORE_FACT_V1',
        '站内业务消息数', 'MESSAGE', 'PLATFORM',
        'COUNT', 'analytics:read', 'MESSAGE', 'user_message',
        '按 created_at 的 UTC 业务日统计成功写入的站内业务消息数，不代表外部订阅送达成功。',
        'ACTIVE'
    ),
    (
        'ANNOUNCEMENT_PUBLISHED_COUNT', 'CORE_FACT_V1',
        '公告发布事实数', 'MESSAGE', 'PLATFORM',
        'COUNT', 'analytics:read', 'ANNOUNCEMENT', 'announcement',
        '按 published_at 的 UTC 业务日统计曾经成功发布的公告数；后续下架不抹除历史发布事实。',
        'ACTIVE'
    ),
    (
        'SHARE_VISIT_COUNT', 'CORE_FACT_V1',
        '分享访问事实数', 'SHARE', 'VILLAGE',
        'COUNT', 'analytics:read', 'VISIT', 'share_visit,share_link',
        '按 visited_at 的 UTC 业务日统计分享访问事实数；访问不等于订单或成交。',
        'ACTIVE'
    ),
    (
        'SHARE_ORDER_ATTRIBUTION_COUNT', 'CORE_FACT_V1',
        '分享订单归因数', 'SHARE', 'VILLAGE',
        'COUNT', 'analytics:read', 'ORDER', 'share_order_attribution',
        '按 attributed_at 的 UTC 业务日统计由真实订单事务写入的分享订单归因记录数。',
        'ACTIVE'
    );

INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('analytics:read', '查看统计投影', 'ANALYTICS', 'READ'),
    ('analytics:automobile:read', '查看广汽统计投影', 'ANALYTICS', 'READ'),
    ('analytics:rebuild', '重建统计投影', 'ANALYTICS', 'REBUILD');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN (
      'analytics:read',
      'analytics:automobile:read',
      'analytics:rebuild'
  )
WHERE role.role_code = 'PLATFORM_ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code = 'analytics:read'
WHERE role.role_code = 'VILLAGE_MANAGER'
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code = 'analytics:automobile:read'
WHERE role.role_code = 'GAC_ADMIN'
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );
