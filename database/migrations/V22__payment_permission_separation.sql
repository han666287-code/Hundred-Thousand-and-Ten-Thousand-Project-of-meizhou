INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('payment:read', '查看支付配置与异常', 'PAYMENT', 'READ'),
    ('payment:config:manage', '维护支付商户草稿', 'PAYMENT', 'MANAGE'),
    ('payment:fund:operate', '执行支付资金核实与异常处置', 'PAYMENT', 'OPERATE');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT rp.role_id, new_permission.id
FROM org_role_permission rp
JOIN org_permission old_permission
  ON old_permission.id = rp.permission_id
 AND old_permission.permission_code = 'payment:manage'
JOIN org_permission new_permission
  ON new_permission.permission_code IN ('payment:read', 'payment:config:manage');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code = 'payment:fund:operate'
WHERE role.role_code = 'PLATFORM_ADMIN';
