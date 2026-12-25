package com.yunshangdongshi.organization.persistence;

import com.yunshangdongshi.organization.domain.DataScopeRow;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface AccessQueryMapper {
    @Select("""
            SELECT DISTINCT p.permission_code
            FROM org_user_role ur
            JOIN org_role r ON r.id = ur.role_id AND r.status = 'ACTIVE'
            JOIN org_role_permission rp ON rp.role_id = r.id
            JOIN org_permission p ON p.id = rp.permission_id AND p.status = 'ACTIVE'
            WHERE ur.user_id = #{userId}
              AND ur.status = 'ACTIVE'
              AND ur.effective_from <= CURRENT_TIMESTAMP(3)
              AND (ur.effective_to IS NULL OR ur.effective_to > CURRENT_TIMESTAMP(3))
            """)
    List<String> selectPermissionCodes(@Param("userId") long userId);

    @Select("""
            SELECT scope_type,
                   target_organization_id,
                   target_village_id,
                   permission_code,
                   effect
            FROM org_data_scope
            WHERE subject_type = 'USER'
              AND subject_id = #{userId}
              AND effective_from <= CURRENT_TIMESTAMP(3)
              AND (effective_to IS NULL OR effective_to > CURRENT_TIMESTAMP(3))
            """)
    List<DataScopeRow> selectScopes(@Param("userId") long userId);

    @Select("""
            SELECT ur.role_id
            FROM org_user_role ur
            JOIN org_role r ON r.id = ur.role_id AND r.status = 'ACTIVE'
            WHERE ur.user_id = #{userId}
              AND ur.status = 'ACTIVE'
              AND ur.effective_from <= CURRENT_TIMESTAMP(3)
              AND (ur.effective_to IS NULL OR ur.effective_to > CURRENT_TIMESTAMP(3))
            """)
    List<Long> selectActiveRoleIds(@Param("userId") long userId);

    @Select("""
            SELECT id FROM org_role
            WHERE role_code = #{roleCode} AND status = 'ACTIVE'
            """)
    Long selectRoleIdByCode(@Param("roleCode") String roleCode);

    @Select("""
            SELECT COUNT(*)
            FROM org_user_role ur
            JOIN org_role r ON r.id = ur.role_id AND r.status = 'ACTIVE'
            WHERE ur.user_id = #{userId}
              AND ur.role_id = #{roleId}
              AND ur.status = 'ACTIVE'
              AND ur.effective_from <= CURRENT_TIMESTAMP(3)
              AND (ur.effective_to IS NULL OR ur.effective_to > CURRENT_TIMESTAMP(3))
            """)
    int countActiveUserRole(
            @Param("userId") long userId,
            @Param("roleId") long roleId
    );
}
