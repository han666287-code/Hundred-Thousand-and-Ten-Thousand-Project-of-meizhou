package com.yunshangdongshi.aftersale.persistence;

import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

public interface AftersaleMapper {
    @Insert("""
            INSERT INTO aftersale_case(
                aftersale_no, order_no, order_item_id, village_id, user_id,
                aftersale_type, reason, status
            ) VALUES (
                #{aftersaleNo}, #{orderNo}, #{orderItemId}, #{villageId}, #{userId},
                #{aftersaleType}, #{reason}, 'PENDING'
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AftersaleRecord record);

    @Select("SELECT id, aftersale_no, order_no, order_item_id, village_id, user_id, aftersale_type, reason, status FROM aftersale_case WHERE aftersale_no = #{no}")
    AftersaleRecord select(@Param("no") String aftersaleNo);

    @Select("""
            SELECT id, aftersale_no, order_no, order_item_id, village_id, user_id,
                   aftersale_type, reason, status
            FROM aftersale_case
            WHERE village_id = #{villageId}
              AND (#{status} IS NULL OR status = #{status})
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<AftersaleRecord> listByVillage(
            @Param("villageId") long villageId,
            @Param("status") String status,
            @Param("limit") int limit
    );

    @Select("""
            SELECT id, aftersale_no, order_no, order_item_id, village_id, user_id,
                   aftersale_type, reason, status
            FROM aftersale_case
            WHERE user_id = #{userId}
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<AftersaleRecord> listByUser(@Param("userId") long userId, @Param("limit") int limit);
    @Update("UPDATE aftersale_case SET status = #{status} WHERE aftersale_no = #{no} AND status <> #{status}")
    int updateStatus(@Param("no") String no, @Param("status") String status);
}

