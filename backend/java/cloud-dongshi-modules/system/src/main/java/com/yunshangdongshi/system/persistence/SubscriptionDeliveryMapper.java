package com.yunshangdongshi.system.persistence;

import com.yunshangdongshi.system.domain.SubscriptionDeliveryRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface SubscriptionDeliveryMapper {
    @Insert("""
            INSERT INTO subscription_message_delivery(
                delivery_no, message_id, user_id, channel, template_code,
                page_path, status, attempt_count, max_attempts,
                retry_sequence, last_error_code, last_error, created_at, updated_at
            ) VALUES (
                #{deliveryNo}, #{messageId}, #{userId}, #{channel}, #{templateCode},
                #{pagePath}, #{status}, #{attemptCount}, #{maxAttempts},
                #{retrySequence}, #{lastErrorCode}, #{lastError}, #{createdAt}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SubscriptionDeliveryRecord delivery);

    @Select("""
            SELECT d.id, d.delivery_no, d.message_id, d.user_id, d.channel,
                   d.template_code, d.page_path, d.status, d.attempt_count,
                   d.max_attempts, d.retry_sequence, d.last_error_code,
                   d.last_error, d.sent_at, d.created_at, d.updated_at,
                   m.title AS message_title, m.business_type, m.business_no
            FROM subscription_message_delivery d
            JOIN user_message m ON m.id = d.message_id
            WHERE d.delivery_no = #{deliveryNo}
            """)
    SubscriptionDeliveryRecord selectByNo(
            @Param("deliveryNo") String deliveryNo
    );

    @Update("""
            UPDATE subscription_message_delivery
            SET status = 'SENT',
                attempt_count = attempt_count + 1,
                last_error_code = NULL,
                last_error = NULL,
                sent_at = #{sentAt},
                updated_at = #{sentAt}
            WHERE delivery_no = #{deliveryNo}
              AND status <> 'SENT'
            """)
    int markSent(
            @Param("deliveryNo") String deliveryNo,
            @Param("sentAt") LocalDateTime sentAt
    );

    @Update("""
            UPDATE subscription_message_delivery
            SET status = #{status},
                attempt_count = attempt_count + 1,
                last_error_code = #{errorCode},
                last_error = #{error},
                updated_at = #{now}
            WHERE delivery_no = #{deliveryNo}
              AND status <> 'SENT'
            """)
    int markFailed(
            @Param("deliveryNo") String deliveryNo,
            @Param("status") String status,
            @Param("errorCode") String errorCode,
            @Param("error") String error,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE subscription_message_delivery
            SET status = 'PENDING',
                retry_sequence = retry_sequence + 1,
                last_error_code = NULL,
                last_error = NULL,
                updated_at = #{now}
            WHERE delivery_no = #{deliveryNo}
              AND status = 'FAILED'
            """)
    int prepareManualRetry(
            @Param("deliveryNo") String deliveryNo,
            @Param("now") LocalDateTime now
    );

    @Select("""
            <script>
            SELECT d.id, d.delivery_no, d.message_id, d.user_id, d.channel,
                   d.template_code, d.page_path, d.status, d.attempt_count,
                   d.max_attempts, d.retry_sequence, d.last_error_code,
                   d.last_error, d.sent_at, d.created_at, d.updated_at,
                   m.title AS message_title, m.business_type, m.business_no
            FROM subscription_message_delivery d
            JOIN user_message m ON m.id = d.message_id
            <where>
                <if test="status != null">AND d.status = #{status}</if>
            </where>
            ORDER BY d.updated_at DESC, d.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<SubscriptionDeliveryRecord> selectAdmin(
            @Param("status") String status,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM subscription_message_delivery d
            <where>
                <if test="status != null">AND d.status = #{status}</if>
            </where>
            </script>
            """)
    long countAdmin(@Param("status") String status);
}
