package com.yunshangdongshi.aftersale.persistence;

import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
import org.apache.ibatis.annotations.*;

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

    @Update("UPDATE aftersale_case SET status = #{status} WHERE aftersale_no = #{no} AND status <> #{status}")
    int updateStatus(@Param("no") String no, @Param("status") String status);
}
