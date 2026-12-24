package com.yunshangdongshi.audit.persistence;

import com.yunshangdongshi.audit.domain.AuditEventView;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface AuditEventMapper {
    @Insert("""
            INSERT INTO audit_event(
                event_no, operator_user_id, organization_id, village_id,
                module_code, action_code, object_type, object_id, result,
                reason, before_summary, after_summary, request_id, occurred_at
            ) VALUES (
                #{eventNo}, #{operatorUserId}, #{organizationId}, #{villageId},
                #{moduleCode}, #{actionCode}, #{objectType}, #{objectId}, #{result},
                #{reason}, #{beforeSummary}, #{afterSummary}, #{requestId}, CURRENT_TIMESTAMP(3)
            )
            """)
    int insert(AuditEventView event);

    @Select("""
            SELECT id, event_no, operator_user_id, organization_id, village_id,
                   module_code, action_code, object_type, object_id, result,
                   reason, CAST(before_summary AS CHAR) AS before_summary,
                   CAST(after_summary AS CHAR) AS after_summary,
                   request_id, occurred_at
            FROM audit_event
            WHERE (#{organizationId} IS NULL OR organization_id = #{organizationId})
              AND (#{villageId} IS NULL OR village_id = #{villageId})
            ORDER BY occurred_at DESC, id DESC
            LIMIT #{limit}
            """)
    List<AuditEventView> selectRecent(
            @Param("organizationId") Long organizationId,
            @Param("villageId") Long villageId,
            @Param("limit") int limit
    );
}
