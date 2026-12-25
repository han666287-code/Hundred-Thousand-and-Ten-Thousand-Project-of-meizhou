package com.yunshangdongshi.aftersale.persistence;

import com.yunshangdongshi.aftersale.domain.AftersaleActionRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface AftersaleActionMapper {
    @Insert("""
            INSERT INTO aftersale_action(
                action_no, aftersale_no, village_id, actor_user_id,
                action_type, from_status, to_status, reason
            ) VALUES (
                #{actionNo}, #{aftersaleNo}, #{villageId}, #{actorUserId},
                #{actionType}, #{fromStatus}, #{toStatus}, #{reason}
            )
            """)
    int insert(AftersaleActionRecord record);

    @Select("""
            SELECT id, action_no, aftersale_no, village_id, actor_user_id,
                   action_type, from_status, to_status, reason, created_at
            FROM aftersale_action
            WHERE aftersale_no = #{aftersaleNo}
            ORDER BY id
            """)
    List<AftersaleActionRecord> list(@Param("aftersaleNo") String aftersaleNo);
}
