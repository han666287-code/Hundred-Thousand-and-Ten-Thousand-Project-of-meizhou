package com.yunshangdongshi.identity.persistence;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface AccountRelationMapper {
    @Insert("""
            INSERT INTO identity_account_relation(
                source_user_id, target_user_id, relation_type, relation_no,
                status, reason, operated_by, operated_at
            ) VALUES (
                #{sourceUserId}, #{targetUserId}, #{relationType}, #{relationNo},
                'ACTIVE', #{reason}, #{operatedBy}, UTC_TIMESTAMP(3)
            )
            """)
    int insert(
            @Param("sourceUserId") long sourceUserId,
            @Param("targetUserId") long targetUserId,
            @Param("relationType") String relationType,
            @Param("relationNo") String relationNo,
            @Param("reason") String reason,
            @Param("operatedBy") long operatedBy
    );

    @Select("""
            SELECT COUNT(1) FROM identity_account_relation
            WHERE source_user_id = #{sourceUserId}
              AND target_user_id = #{targetUserId}
              AND relation_type = #{relationType}
              AND status = 'ACTIVE'
            """)
    int countActive(
            @Param("sourceUserId") long sourceUserId,
            @Param("targetUserId") long targetUserId,
            @Param("relationType") String relationType
    );
}
