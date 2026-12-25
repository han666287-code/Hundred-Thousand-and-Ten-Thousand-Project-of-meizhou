package com.yunshangdongshi.payment.persistence;

import com.yunshangdongshi.payment.domain.PaymentPlatformReconciliationFact;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Read-only platform projection for reconciliation. Reconciliation never
 * updates payment or refund business records.
 */
public interface PaymentReconciliationPlatformMapper {
    @Select("""
            <script>
            SELECT
                plans.order_no AS business_no,
                transactions.transaction_no AS platform_record_no,
                transactions.channel_transaction_no AS channel_record_no,
                plans.channel AS channel,
                transactions.merchant_config_no,
                transactions.amount,
                transactions.status,
                transactions.created_at AS occurred_at
            FROM payment_transaction transactions
            JOIN payment_plan plans
              ON plans.payment_plan_no = transactions.payment_plan_no
            WHERE transactions.created_at &gt;= #{fromInclusive}
              AND transactions.created_at &lt; #{toExclusive}
              AND plans.channel = #{channel}
              <if test="merchantConfigNo != null">
                AND transactions.merchant_config_no = #{merchantConfigNo}
              </if>
            ORDER BY transactions.created_at, transactions.transaction_no
            </script>
            """)
    List<PaymentPlatformReconciliationFact> selectPaymentFacts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("channel") String channel,
            @Param("merchantConfigNo") String merchantConfigNo
    );

    @Select("""
            <script>
            SELECT
                refunds.refund_no AS business_no,
                attempts.attempt_no AS platform_record_no,
                attempts.channel_refund_no AS channel_record_no,
                plans.channel AS channel,
                attempts.merchant_config_no,
                attempts.amount,
                attempts.status,
                attempts.created_at AS occurred_at
            FROM refund_transaction attempts
            JOIN refund_order refunds
              ON refunds.refund_no = attempts.refund_no
            JOIN payment_plan plans
              ON plans.payment_plan_no = refunds.payment_plan_no
            WHERE attempts.created_at &gt;= #{fromInclusive}
              AND attempts.created_at &lt; #{toExclusive}
              AND plans.channel = #{channel}
              <if test="merchantConfigNo != null">
                AND attempts.merchant_config_no = #{merchantConfigNo}
              </if>
            ORDER BY attempts.created_at, attempts.attempt_no
            </script>
            """)
    List<PaymentPlatformReconciliationFact> selectRefundFacts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("channel") String channel,
            @Param("merchantConfigNo") String merchantConfigNo
    );
}
