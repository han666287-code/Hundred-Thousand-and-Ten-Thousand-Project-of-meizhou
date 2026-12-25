INSERT INTO org_permission(permission_code, permission_name, resource_type, action_type)
VALUES
    ('village:operations:read', '查看本村经营看板', 'VILLAGE', 'READ'),
    ('village:supervision:read', '平台监督查看村庄运营', 'VILLAGE', 'READ'),
    ('village:manager:manage', '管理村庄负责人授权', 'VILLAGE', 'MANAGE');

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN (
      'village:supervision:read',
      'village:manager:manage'
  )
WHERE role.role_code = 'PLATFORM_ADMIN';

INSERT INTO org_role(role_code, role_name, status)
SELECT 'VILLAGE_MANAGER', '村级负责人', 'ACTIVE'
WHERE NOT EXISTS (
    SELECT 1 FROM org_role WHERE role_code = 'VILLAGE_MANAGER'
);

INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code IN (
      'village:operations:read',
      'order:manage',
      'order:read',
      'logistics:manage',
      'aftersale:manage',
      'inventory:manage',
      'inventory:read',
      'product:manage',
      'product:read',
      'review:manage',
      'payment:read'
  )
WHERE role.role_code = 'VILLAGE_MANAGER';

CREATE INDEX idx_village_manager_user
    ON village_manager_assignment(user_id, village_id, status);

INSERT INTO village_manager_assignment(
    village_id, village_manager_assignment_no, user_id, role_id,
    effective_from, effective_to, status, changed_by, change_reason
)
SELECT
    scope.target_village_id,
    CONCAT('VMA-BACKFILL-', scope.id),
    scope.subject_id,
    role_grant.role_id,
    scope.effective_from,
    scope.effective_to,
    'ACTIVE',
    scope.subject_id,
    'V28 迁移已有村级数据范围'
FROM org_data_scope scope
JOIN (
    SELECT subject_id, target_village_id, MIN(id) AS id
    FROM org_data_scope
    WHERE subject_type = 'USER'
      AND scope_type = 'VILLAGE'
      AND effect = 'ALLOW'
      AND target_village_id IS NOT NULL
      AND effective_from <= CURRENT_TIMESTAMP
      AND (effective_to IS NULL OR effective_to > CURRENT_TIMESTAMP)
    GROUP BY subject_id, target_village_id
) picked ON picked.id = scope.id
JOIN (
    SELECT user_id, MIN(role_id) AS role_id
    FROM org_user_role
    WHERE status = 'ACTIVE'
      AND effective_from <= CURRENT_TIMESTAMP
      AND (effective_to IS NULL OR effective_to > CURRENT_TIMESTAMP)
    GROUP BY user_id
) role_grant ON role_grant.user_id = scope.subject_id
WHERE NOT EXISTS (
    SELECT 1
    FROM village_manager_assignment assignment
    WHERE assignment.village_id = scope.target_village_id
      AND assignment.user_id = scope.subject_id
      AND assignment.status = 'ACTIVE'
);
