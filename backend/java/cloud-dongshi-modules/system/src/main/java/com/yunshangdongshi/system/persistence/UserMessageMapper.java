package com.yunshangdongshi.system.persistence;

import com.yunshangdongshi.system.domain.UserMessageRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface UserMessageMapper {
    @Insert("""
            INSERT IGNORE INTO user_message(
                message_no, user_id, message_type, business_type, business_no,
                title, content, link_path, status, created_at
            ) VALUES (
                #{messageNo}, #{userId}, #{messageType}, #{businessType}, #{businessNo},
                #{title}, #{content}, #{linkPath}, 'UNREAD', #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertIgnore(UserMessageRecord message);

    @Select("""
            SELECT id, message_no, user_id, message_type, business_type,
                   business_no, title, content, link_path, status, read_at,
                   created_at
            FROM user_message
            WHERE user_id = #{userId}
              AND business_type = #{businessType}
              AND business_no = #{businessNo}
            """)
    UserMessageRecord selectByFact(
            @Param("userId") long userId,
            @Param("businessType") String businessType,
            @Param("businessNo") String businessNo
    );

    @Select("""
            SELECT id, message_no, user_id, message_type, business_type,
                   business_no, title, content, link_path, status, read_at,
                   created_at
            FROM user_message
            WHERE message_no = #{messageNo} AND user_id = #{userId}
            """)
    UserMessageRecord selectByNoForUser(
            @Param("messageNo") String messageNo,
            @Param("userId") long userId
    );

    @Update("""
            UPDATE user_message
            SET status = 'READ',
                read_at = COALESCE(read_at, #{readAt})
            WHERE message_no = #{messageNo}
              AND user_id = #{userId}
            """)
    int markRead(
            @Param("messageNo") String messageNo,
            @Param("userId") long userId,
            @Param("readAt") LocalDateTime readAt
    );
}
