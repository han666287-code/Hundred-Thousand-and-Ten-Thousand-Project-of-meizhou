package com.yunshangdongshi.village.persistence;

import com.yunshangdongshi.village.domain.VillageManagerAssignmentRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface VillageManagerAssignmentMapper {
    @Insert("""
            INSERT INTO village_manager_assignment(
                village_id, village_manager_assignment_no, user_id, role_id,
                effective_from, effective_to, status, changed_by, change_reason
            ) VALUES (
                #{villageId}, #{assignmentNo}, #{userId}, #{roleId},
                #{effectiveFrom}, #{effectiveTo}, 'ACTIVE',
                #{changedBy}, #{changeReason}
            )
            """)
    int insert(
            @Param("villageId") long villageId,
            @Param("assignmentNo") String assignmentNo,
            @Param("userId") long userId,
            @Param("roleId") long roleId,
            @Param("effectiveFrom") LocalDateTime effectiveFrom,
            @Param("effectiveTo") LocalDateTime effectiveTo,
            @Param("changedBy") long changedBy,
            @Param("changeReason") String changeReason
    );

    @Select("""
            SELECT COUNT(*)
            FROM village_manager_assignment
            WHERE village_id = #{villageId}
              AND user_id = #{userId}
              AND status = 'ACTIVE'
              AND (#{effectiveTo} IS NULL OR effective_from < #{effectiveTo})
              AND (effective_to IS NULL OR effective_to > #{effectiveFrom})
            """)
    int countOverlapping(
            @Param("villageId") long villageId,
            @Param("userId") long userId,
            @Param("effectiveFrom") LocalDateTime effectiveFrom,
            @Param("effectiveTo") LocalDateTime effectiveTo
    );

    @Select("""
            SELECT assignment.id, assignment.village_id,
                   assignment.village_manager_assignment_no AS assignment_no,
                   assignment.user_id, assignment.role_id,
                   role.role_code, assignment.effective_from,
                   assignment.effective_to, assignment.status,
                   assignment.changed_by, assignment.change_reason,
                   assignment.created_at
            FROM village_manager_assignment assignment
            JOIN org_role role ON role.id = assignment.role_id
            WHERE assignment.village_id = #{villageId}
            ORDER BY assignment.id DESC
            """)
    List<VillageManagerAssignmentRecord> listByVillage(
            @Param("villageId") long villageId
    );

    @Select("""
            SELECT assignment.id, assignment.village_id,
                   assignment.village_manager_assignment_no AS assignment_no,
                   assignment.user_id, assignment.role_id,
                   role.role_code, assignment.effective_from,
                   assignment.effective_to, assignment.status,
                   assignment.changed_by, assignment.change_reason,
                   assignment.created_at
            FROM village_manager_assignment assignment
            JOIN org_role role ON role.id = assignment.role_id
            WHERE assignment.village_manager_assignment_no = #{assignmentNo}
            """)
    VillageManagerAssignmentRecord selectByNo(
            @Param("assignmentNo") String assignmentNo
    );

    @Select("""
            SELECT assignment.id, assignment.village_id,
                   assignment.village_manager_assignment_no AS assignment_no,
                   assignment.user_id, assignment.role_id,
                   role.role_code, assignment.effective_from,
                   assignment.effective_to, assignment.status,
                   assignment.changed_by, assignment.change_reason,
                   assignment.created_at
            FROM village_manager_assignment assignment
            JOIN org_role role ON role.id = assignment.role_id
            WHERE assignment.village_manager_assignment_no = #{assignmentNo}
            FOR UPDATE
            """)
    VillageManagerAssignmentRecord selectByNoForUpdate(
            @Param("assignmentNo") String assignmentNo
    );

    @Update("""
            UPDATE village_manager_assignment
            SET status = #{status},
                effective_to = CASE
                    WHEN effective_to IS NULL OR effective_to > #{effectiveTo}
                        THEN #{effectiveTo}
                    ELSE effective_to
                END
            WHERE village_manager_assignment_no = #{assignmentNo}
              AND status = 'ACTIVE'
            """)
    int deactivate(
            @Param("assignmentNo") String assignmentNo,
            @Param("status") String status,
            @Param("effectiveTo") LocalDateTime effectiveTo
    );

    @Select("""
            SELECT COUNT(*)
            FROM village_manager_assignment
            WHERE user_id = #{userId}
              AND village_id = #{villageId}
              AND status = 'ACTIVE'
              AND effective_from <= #{now}
              AND (effective_to IS NULL OR effective_to > #{now})
            """)
    int countActiveForUserVillage(
            @Param("userId") long userId,
            @Param("villageId") long villageId,
            @Param("now") LocalDateTime now
    );

    @Select("""
            SELECT COUNT(*)
            FROM village_manager_assignment
            WHERE user_id = #{userId}
              AND village_id = #{villageId}
              AND status = 'ACTIVE'
              AND effective_from <= #{now}
              AND (effective_to IS NULL OR effective_to > #{now})
            """)
    int countActiveAssignment(
            @Param("userId") long userId,
            @Param("villageId") long villageId,
            @Param("now") LocalDateTime now
    );

    @Select("""
            SELECT COUNT(*)
            FROM village_manager_assignment
            WHERE village_id = #{villageId}
              AND status = 'ACTIVE'
              AND effective_from <= #{now}
              AND (effective_to IS NULL OR effective_to > #{now})
            """)
    int countActiveByVillage(
            @Param("villageId") long villageId,
            @Param("now") LocalDateTime now
    );
}
