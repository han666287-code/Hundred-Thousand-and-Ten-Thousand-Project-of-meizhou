package com.yunshangdongshi.payment.persistence;

import com.yunshangdongshi.payment.domain.PaymentPlanRecord;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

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
            SELECT channel_transaction_no FROM payment_transaction
            WHERE payment_plan_no = #{planNo}
            ORDER BY id DESC LIMIT 1
            """)
    String selectChannelTransactionNo(@Param("planNo") String planNo);

    @Select("""
            SELECT id, payment_plan_no, order_no, user_id, village_id, amount, channel, status
            FROM payment_plan WHERE order_no = #{orderNo}
            ORDER BY id DESC LIMIT 1
            """)
    PaymentPlanRecord selectLatestPlan(@Param("orderNo") String orderNo);

    @Select("SELECT created_at FROM payment_plan WHERE payment_plan_no = #{planNo}")
    LocalDateTime selectPlanCreatedAt(@Param("planNo") String planNo);

    @Select("""
            SELECT id, payment_plan_no, order_no, user_id, village_id, amount, channel, status
            FROM payment_plan
            WHERE status = 'PENDING' AND created_at < #{cutoff}
            ORDER BY id
            LIMIT #{limit}
            """)
    List<PaymentPlanRecord> selectExpiredPendingPlans(
            @Param("cutoff") LocalDateTime cutoff,
            @Param("limit") int limit
    );

    @Select("SELECT CURRENT_TIMESTAMP")
    LocalDateTime currentTimestamp();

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

    @Update("UPDATE payment_plan SET status = 'CLOSED' WHERE payment_plan_no = #{planNo} AND status = 'PENDING'")
    int markPlanClosed(@Param("planNo") String planNo);

    @Select("""
            SELECT COALESCE(SUM(amount), 0) FROM refund_order
            WHERE order_no = #{orderNo} AND status = 'SUCCESS'
            """)
    BigDecimal totalRefunded(@Param("orderNo") String orderNo);

    @Select("""
            SELECT refund_no, order_no, payment_plan_no, amount, status, idempotency_key
            FROM refund_order WHERE idempotency_key = #{key}
            """)
    RefundRecord selectRefundByIdempotency(@Param("key") String key);

    @Insert("""
            INSERT INTO refund_order(
                refund_no, order_no, payment_plan_no, amount, status, idempotency_key
            ) VALUES (#{refundNo}, #{orderNo}, #{planNo}, #{amount}, 'SUCCESS', #{key})
            """)
    int insertRefund(@Param("refundNo") String refundNo, @Param("orderNo") String orderNo,
                     @Param("planNo") String planNo, @Param("amount") BigDecimal amount,
                     @Param("key") String key);

    @Insert("""
            INSERT INTO payment_exception(
                exception_no, order_no, payment_plan_no, channel_transaction_no,
                exception_type, payload, status
            ) VALUES (
                #{exceptionNo}, #{orderNo}, #{planNo}, #{channelNo},
                #{type}, #{payload}, 'OPEN'
            )
            """)
    int insertException(
            @Param("exceptionNo") String exceptionNo,
            @Param("orderNo") String orderNo,
            @Param("planNo") String planNo,
            @Param("channelNo") String channelNo,
            @Param("type") String type,
            @Param("payload") String payload
    );

    @Select("""
            SELECT id, exception_no, order_no, payment_plan_no, channel_transaction_no,
                   exception_type, payload, status, resolution, created_at
            FROM payment_exception
            WHERE (#{status} IS NULL OR status = #{status})
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<PaymentExceptionRecord> selectExceptions(@Param("status") String status, @Param("limit") int limit);

    @Update("""
            UPDATE payment_exception
            SET status = 'RESOLVED', resolution = #{resolution}, updated_at = CURRENT_TIMESTAMP
            WHERE exception_no = #{exceptionNo} AND status = 'OPEN'
            """)
    int resolveException(@Param("exceptionNo") String exceptionNo, @Param("resolution") String resolution);

    class RefundRecord {
        private Long id;
        private String refundNo;
        private String orderNo;
        private String paymentPlanNo;
        private BigDecimal amount;
        private String status;
        private String idempotencyKey;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getRefundNo() { return refundNo; }
        public void setRefundNo(String refundNo) { this.refundNo = refundNo; }
        public String getOrderNo() { return orderNo; }
        public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
        public String getPaymentPlanNo() { return paymentPlanNo; }
        public void setPaymentPlanNo(String paymentPlanNo) { this.paymentPlanNo = paymentPlanNo; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getIdempotencyKey() { return idempotencyKey; }
        public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    }

    class PaymentExceptionRecord {
        private Long id;
        private String exceptionNo;
        private String orderNo;
        private String paymentPlanNo;
        private String channelTransactionNo;
        private String exceptionType;
        private String payload;
        private String status;
        private String resolution;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getExceptionNo() { return exceptionNo; }
        public void setExceptionNo(String exceptionNo) { this.exceptionNo = exceptionNo; }
        public String getOrderNo() { return orderNo; }
        public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
        public String getPaymentPlanNo() { return paymentPlanNo; }
        public void setPaymentPlanNo(String paymentPlanNo) { this.paymentPlanNo = paymentPlanNo; }
        public String getChannelTransactionNo() { return channelTransactionNo; }
        public void setChannelTransactionNo(String channelTransactionNo) { this.channelTransactionNo = channelTransactionNo; }
        public String getExceptionType() { return exceptionType; }
        public void setExceptionType(String exceptionType) { this.exceptionType = exceptionType; }
        public String getPayload() { return payload; }
        public void setPayload(String payload) { this.payload = payload; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getResolution() { return resolution; }
        public void setResolution(String resolution) { this.resolution = resolution; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
