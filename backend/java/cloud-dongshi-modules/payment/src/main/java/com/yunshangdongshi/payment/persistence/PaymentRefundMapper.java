package com.yunshangdongshi.payment.persistence;

import com.yunshangdongshi.payment.domain.RefundOrderRecord;
import com.yunshangdongshi.payment.domain.RefundTransactionRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentRefundMapper {
    @Select("""
            SELECT id, refund_no, order_no, payment_plan_no, aftersale_no,
                   amount, wechat_refund_amount, virtual_currency_refund_amount,
                   merchant_config_no, composition_version, status,
                   channel_refund_no, failure_reason, idempotency_key,
                   created_at, updated_at
            FROM refund_order
            WHERE idempotency_key = #{key}
            """)
    RefundOrderRecord selectByIdempotency(@Param("key") String key);

    @Select("""
            SELECT id, refund_no, order_no, payment_plan_no, aftersale_no,
                   amount, wechat_refund_amount, virtual_currency_refund_amount,
                   merchant_config_no, composition_version, status,
                   channel_refund_no, failure_reason, idempotency_key,
                   created_at, updated_at
            FROM refund_order
            WHERE refund_no = #{refundNo}
            FOR UPDATE
            """)
    RefundOrderRecord selectForUpdate(@Param("refundNo") String refundNo);

    @Select("""
            SELECT id, refund_no, order_no, payment_plan_no, aftersale_no,
                   amount, wechat_refund_amount, virtual_currency_refund_amount,
                   merchant_config_no, composition_version, status,
                   channel_refund_no, failure_reason, idempotency_key,
                   created_at, updated_at
            FROM refund_order
            WHERE refund_no = #{refundNo}
            """)
    RefundOrderRecord selectByRefundNo(@Param("refundNo") String refundNo);

    @Select("""
            SELECT id, refund_no, order_no, payment_plan_no, aftersale_no,
                   amount, wechat_refund_amount, virtual_currency_refund_amount,
                   merchant_config_no, composition_version, status,
                   channel_refund_no, failure_reason, idempotency_key,
                   created_at, updated_at
            FROM refund_order
            WHERE order_no = #{orderNo}
            ORDER BY id DESC
            """)
    List<RefundOrderRecord> listByOrderNo(@Param("orderNo") String orderNo);

    @Select("""
            SELECT COALESCE(SUM(wechat_refund_amount), 0)
            FROM refund_order
            WHERE order_no = #{orderNo} AND status = 'SUCCESS'
            """)
    BigDecimal totalWechatRefunded(@Param("orderNo") String orderNo);

    @Select("""
            SELECT COALESCE(SUM(virtual_currency_refund_amount), 0)
            FROM refund_order
            WHERE order_no = #{orderNo} AND status = 'SUCCESS'
            """)
    BigDecimal totalVirtualRefunded(@Param("orderNo") String orderNo);

    @Insert("""
            INSERT INTO refund_order(
                refund_no, order_no, payment_plan_no, aftersale_no,
                amount, wechat_refund_amount, virtual_currency_refund_amount,
                merchant_config_no, composition_version, status, idempotency_key
            ) VALUES (
                #{refundNo}, #{orderNo}, #{planNo}, #{aftersaleNo},
                #{amount}, #{wechatAmount}, #{virtualAmount},
                #{merchantConfigNo}, #{compositionVersion}, 'PENDING', #{key}
            )
            """)
    int insertRefundOrder(
            @Param("refundNo") String refundNo,
            @Param("orderNo") String orderNo,
            @Param("planNo") String planNo,
            @Param("aftersaleNo") String aftersaleNo,
            @Param("amount") BigDecimal amount,
            @Param("wechatAmount") BigDecimal wechatAmount,
            @Param("virtualAmount") BigDecimal virtualAmount,
            @Param("merchantConfigNo") String merchantConfigNo,
            @Param("compositionVersion") Integer compositionVersion,
            @Param("key") String key
    );

    @Insert("""
            INSERT INTO refund_transaction(
                attempt_no, refund_no, channel, merchant_config_no, amount, status
            ) VALUES (
                #{attemptNo}, #{refundNo}, 'WECHAT',
                #{merchantConfigNo}, #{amount}, 'PENDING'
            )
            """)
    int insertAttempt(
            @Param("attemptNo") String attemptNo,
            @Param("refundNo") String refundNo,
            @Param("merchantConfigNo") String merchantConfigNo,
            @Param("amount") BigDecimal amount
    );

    @Update("""
            UPDATE refund_transaction
            SET status = #{status},
                channel_refund_no = COALESCE(#{channelRefundNo}, channel_refund_no),
                result_message = #{message},
                result_at = CASE
                    WHEN #{status} IN ('SUCCESS', 'FAILED') THEN CURRENT_TIMESTAMP
                    ELSE result_at
                END
            WHERE attempt_no = #{attemptNo}
            """)
    int updateAttempt(
            @Param("attemptNo") String attemptNo,
            @Param("status") String status,
            @Param("channelRefundNo") String channelRefundNo,
            @Param("message") String message
    );

    @Select("""
            SELECT id, attempt_no, refund_no, channel, merchant_config_no,
                   channel_refund_no, amount, status, result_message,
                   requested_at, result_at, created_at, updated_at
            FROM refund_transaction
            WHERE refund_no = #{refundNo}
            ORDER BY id
            """)
    List<RefundTransactionRecord> selectAttempts(@Param("refundNo") String refundNo);

    @Update("""
            UPDATE refund_order
            SET status = 'SUCCESS',
                channel_refund_no = #{channelRefundNo},
                failure_reason = NULL
            WHERE refund_no = #{refundNo}
              AND status IN ('PENDING', 'PROCESSING', 'UNKNOWN')
            """)
    int markRefundSuccess(
            @Param("refundNo") String refundNo,
            @Param("channelRefundNo") String channelRefundNo
    );

    @Update("""
            UPDATE refund_order
            SET status = #{status}, failure_reason = #{failureReason}
            WHERE refund_no = #{refundNo}
              AND status IN ('PENDING', 'PROCESSING', 'UNKNOWN')
            """)
    int markRefundNonSuccess(
            @Param("refundNo") String refundNo,
            @Param("status") String status,
            @Param("failureReason") String failureReason
    );

    @Insert("""
            INSERT IGNORE INTO refund_callback_record(
                callback_no, refund_no, channel_refund_no, amount,
                callback_status, signature_valid, payload_digest,
                processing_status, result_message
            ) VALUES (
                #{callbackNo}, #{refundNo}, #{channelRefundNo}, #{amount},
                #{callbackStatus}, #{signatureValid}, #{payloadDigest},
                #{processingStatus}, #{resultMessage}
            )
            """)
    int insertCallback(
            @Param("callbackNo") String callbackNo,
            @Param("refundNo") String refundNo,
            @Param("channelRefundNo") String channelRefundNo,
            @Param("amount") BigDecimal amount,
            @Param("callbackStatus") String callbackStatus,
            @Param("signatureValid") boolean signatureValid,
            @Param("payloadDigest") String payloadDigest,
            @Param("processingStatus") String processingStatus,
            @Param("resultMessage") String resultMessage
    );

    @Update("""
            UPDATE refund_callback_record
            SET processing_status = 'PROCESSED'
            WHERE callback_no = #{callbackNo} AND processing_status = 'RECEIVED'
            """)
    int markCallbackProcessed(@Param("callbackNo") String callbackNo);
}
