package com.yunshangdongshi.organization.persistence;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface AuthorizationGrantMapper {
    @Select("""
            SELECT id FROM org_user_role
            WHERE user_id = #{userId} AND role_id = #{roleId}
            """)
    Long selectUserRoleId(
            @Param("userId") long userId,
            @Param("roleId") long roleId
    );

    @Update("""
            UPDATE org_user_role
            SET status = 'ACTIVE',
                granted_by = #{grantedBy},
                effective_from = CASE
                    WHEN effective_from < #{effectiveFrom}
                        THEN effective_from
                    ELSE #{effectiveFrom}
                END,
                effective_to = NULL
            WHERE id = #{id}
            """)
    int activateUserRole(
            @Param("id") long id,
            @Param("grantedBy") long grantedBy,
            @Param("effectiveFrom") LocalDateTime effectiveFrom
    );

    @Insert("""
            INSERT INTO org_user_role(
                user_id, role_id, granted_by, effective_from, status
            ) VALUES (
                #{userId}, #{roleId}, #{grantedBy}, #{effectiveFrom}, 'ACTIVE'
            )
            """)
    int insertUserRole(
            @Param("userId") long userId,
            @Param("roleId") long roleId,
            @Param("grantedBy") long grantedBy,
            @Param("effectiveFrom") LocalDateTime effectiveFrom
    );

    @Update("""
            UPDATE org_data_scope
            SET effective_to = #{effectiveTo}
            WHERE subject_type = 'USER'
              AND subject_id = #{userId}
              AND scope_type = 'VILLAGE'
              AND target_village_id = #{villageId}
              AND permission_code IS NULL
              AND effect = 'ALLOW'
              AND (effective_to IS NULL OR effective_to > #{effectiveTo})
            """)
    int expireVillageScopes(
            @Param("userId") long userId,
            @Param("villageId") long villageId,
            @Param("effectiveTo") LocalDateTime effectiveTo
    );

    @Insert("""
            INSERT INTO org_data_scope(
                subject_type, subject_id, scope_type, target_village_id,
                permission_code, effect, effective_from, effective_to
            ) VALUES (
                'USER', #{userId}, 'VILLAGE', #{villageId},
                NULL, 'ALLOW', #{effectiveFrom}, #{effectiveTo}
            )
            """)
    int insertVillageScope(
            @Param("userId") long userId,
            @Param("villageId") long villageId,
            @Param("effectiveFrom") LocalDateTime effectiveFrom,
            @Param("effectiveTo") LocalDateTime effectiveTo
    );
}
