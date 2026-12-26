INSERT INTO org_role_permission(role_id, permission_id)
SELECT role.id, permission.id
FROM org_role role
JOIN org_permission permission
  ON permission.permission_code = 'file:read'
WHERE role.role_code = 'VILLAGE_MANAGER'
  AND NOT EXISTS (
      SELECT 1
      FROM org_role_permission existing
      WHERE existing.role_id = role.id
        AND existing.permission_id = permission.id
  );

UPDATE file_metadata
SET village_id = (
    SELECT ac.village_id
    FROM aftersale_evidence ae
    JOIN aftersale_case ac ON ac.aftersale_no = ae.aftersale_no
    WHERE ae.file_no = file_metadata.file_no
    ORDER BY ac.id
    LIMIT 1
)
WHERE village_id IS NULL
  AND EXISTS (
      SELECT 1
      FROM aftersale_evidence ae
      WHERE ae.file_no = file_metadata.file_no
  );

UPDATE file_metadata
SET organization_id = (
    SELECT v.organization_id
    FROM aftersale_evidence ae
    JOIN aftersale_case ac ON ac.aftersale_no = ae.aftersale_no
    JOIN village v ON v.id = ac.village_id
    WHERE ae.file_no = file_metadata.file_no
      AND v.organization_id IS NOT NULL
    ORDER BY ac.id
    LIMIT 1
)
WHERE organization_id IS NULL
  AND EXISTS (
      SELECT 1
      FROM aftersale_evidence ae
      JOIN aftersale_case ac ON ac.aftersale_no = ae.aftersale_no
      JOIN village v ON v.id = ac.village_id
      WHERE ae.file_no = file_metadata.file_no
        AND v.organization_id IS NOT NULL
  );
