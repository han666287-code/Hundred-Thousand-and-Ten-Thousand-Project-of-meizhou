package com.yunshangdongshi.payment.persistence;

import com.yunshangdongshi.payment.domain.PaymentPlanRecord;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;

public interface PaymentMapper {
    @Insert("""
            INSERT INTO payment_plan(
                payment_plan_no, order_no, user_id, village_id, amount,
                channel, status, idempotency_key
            ) VALUES (
                #{planNo}, #{orderNo}, #{userId}, #{villageId}, #{amount},
                #{channel}, 'PENDING', #{idempotencyKey}
            )
            """)
    int insertPlan(@Param("planNo") String planNo, @Param("orderNo") String orderNo,
                   @Param("userId") long userId, @Param("villageId") long villageId,
                   @Param("amount") BigDecimal amount, @Param("channel") String channel,
                   @Param("idempotencyKey") String key);

    @Select("""
            SELECT id, payment_plan_no, order_no, user_id, village_id, amount, channel, status
            FROM payment_plan
            WHERE user_id = #{userId} AND idempotency_key = #{key}
            """)
    PaymentPlanRecord selectPlanByIdempotency(@Param("userId") long userId, @Param("key") String key);

    @Select("""
            SELECT id, payment_plan_no, order_no, user_id, village_id, amount, channel, status
            FROM payment_plan WHERE payment_plan_no = #{planNo}
            """)
    PaymentPlanRecord selectPlan(@Param("planNo") String planNo);

    @Select("""
            SELECT payment_plan_no FROM payment_transaction
            WHERE channel_transaction_no = #{channelNo}
            """)
    String selectPlanByChannel(@Param("channelNo") String channelNo);

    @Select("""
            SELECT id, payment_plan_no, order_no, user_id, village_id, amount, channel, status
            FROM payment_plan WHERE order_no = #{orderNo}
            ORDER BY id DESC LIMIT 1
            """)
    PaymentPlanRecord selectLatestPlan(@Param("orderNo") String orderNo);

    @Insert("""
            INSERT INTO payment_transaction(
                transaction_no, payment_plan_no, channel_transaction_no, amount, status
            ) VALUES (#{transactionNo}, #{planNo}, #{channelNo}, #{amount}, 'PENDING')
            """)
    int insertTransaction(@Param("transactionNo") String transactionNo,
                          @Param("planNo") String planNo,
                          @Param("channelNo") String channelNo,
                          @Param("amount") BigDecimal amount);

    @Update("""
            UPDATE payment_transaction
            SET status = 'SUCCESS', paid_at = CURRENT_TIMESTAMP, callback_payload = #{payload}
            WHERE channel_transaction_no = #{channelNo} AND status <> 'SUCCESS'
            """)
    int markTransactionSuccess(@Param("channelNo") String channelNo, @Param("payload") String payload);

    @Update("UPDATE payment_plan SET status = 'PAID' WHERE payment_plan_no = #{planNo} AND status = 'PENDING'")
    int markPlanPaid(@Param("planNo") String planNo);

    @Select("""
            SELECT COALESCE(SUM(amount), 0) FROM refund_order
            WHERE order_no = #{orderNo} AND status = 'SUCCESS'
            """)
    BigDecimal totalRefunded(@Param("orderNo") String orderNo);

    @Insert("""
            INSERT INTO refund_order(
                refund_no, order_no, payment_plan_no, amount, status, idempotency_key
            ) VALUES (#{refundNo}, #{orderNo}, #{planNo}, #{amount}, 'SUCCESS', #{key})
            """)
    int insertRefund(@Param("refundNo") String refundNo, @Param("orderNo") String orderNo,
                     @Param("planNo") String planNo, @Param("amount") BigDecimal amount,
                     @Param("key") String key);
}
