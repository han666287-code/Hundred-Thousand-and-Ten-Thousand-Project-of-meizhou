package com.yunshangdongshi.finance.persistence;

import com.yunshangdongshi.finance.domain.FinanceOrderFact;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Read-only finance projection. Writes remain owned by order, payment and
 * commission modules.
 */
public interface FinanceReportMapper {
    @Select("""
            <script>
            SELECT
                orders.order_no,
                orders.village_id,
                orders.order_status,
                orders.payment_status,
                orders.delivery_status,
                orders.created_at,
                orders.paid_at,
                orders.total_amount AS goods_amount,
                orders.freight_amount,
                orders.pay_amount AS order_payable_amount,
                orders.paid_amount,
                COALESCE(payments.paid_wechat_amount, 0) AS paid_wechat_amount,
                COALESCE(payments.paid_virtual_amount, 0) AS paid_virtual_amount,
                COALESCE(refunds.refund_amount, 0) AS refund_amount,
                COALESCE(refunds.refund_wechat_amount, 0) AS refund_wechat_amount,
                COALESCE(refunds.refund_virtual_amount, 0) AS refund_virtual_amount,
                accrual.status AS accrual_status,
                accrual.commission_rate,
                accrual.commission_base,
                accrual.accrued_amount AS accrued_commission_amount,
                COALESCE(adjustments.confirmed_adjustment_amount, 0)
                    AS confirmed_commission_adjustment_amount,
                COALESCE(adjustments.pending_adjustment_count, 0)
                    AS pending_commission_adjustment_count
            FROM sales_order orders
            LEFT JOIN (
                SELECT
                    order_no,
                    SUM(CASE WHEN status = 'PAID' THEN wechat_amount ELSE 0 END)
                        AS paid_wechat_amount,
                    SUM(CASE WHEN status = 'PAID' THEN virtual_currency_amount ELSE 0 END)
                        AS paid_virtual_amount
                FROM payment_plan
                GROUP BY order_no
            ) payments ON payments.order_no = orders.order_no
            LEFT JOIN (
                SELECT
                    order_no,
                    SUM(amount) AS refund_amount,
                    SUM(wechat_refund_amount) AS refund_wechat_amount,
                    SUM(virtual_currency_refund_amount) AS refund_virtual_amount
                FROM refund_order
                WHERE status = 'SUCCESS'
                GROUP BY order_no
            ) refunds ON refunds.order_no = orders.order_no
            LEFT JOIN commission_accrual accrual
                ON accrual.order_no = orders.order_no
            LEFT JOIN (
                SELECT
                    accrual_id,
                    SUM(CASE WHEN status = 'CONFIRMED'
                        THEN COALESCE(adjustment_amount, 0) ELSE 0 END)
                        AS confirmed_adjustment_amount,
                    SUM(CASE WHEN status = 'PENDING_CONFIRMATION'
                        THEN 1 ELSE 0 END) AS pending_adjustment_count
                FROM commission_adjustment
                GROUP BY accrual_id
            ) adjustments ON adjustments.accrual_id = accrual.id
            WHERE orders.created_at &gt;= #{fromInclusive}
              AND orders.created_at &lt; #{toExclusive}
              <choose>
                <when test="requestedVillageId != null">
                  AND orders.village_id = #{requestedVillageId}
                </when>
                <when test="!allVillages">
                  AND orders.village_id IN
                  <foreach collection="allowedVillageIds"
                           item="villageId"
                           open="("
                           separator=","
                           close=")">
                    #{villageId}
                  </foreach>
                </when>
              </choose>
              <if test="deniedVillageIds != null and !deniedVillageIds.isEmpty()">
                AND orders.village_id NOT IN
                <foreach collection="deniedVillageIds"
                         item="villageId"
                         open="("
                         separator=","
                         close=")">
                  #{villageId}
                </foreach>
              </if>
            ORDER BY orders.created_at, orders.order_no
            LIMIT #{limit}
            </script>
            """)
    List<FinanceOrderFact> selectOrderFacts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("requestedVillageId") Long requestedVillageId,
            @Param("allVillages") boolean allVillages,
            @Param("allowedVillageIds") List<Long> allowedVillageIds,
            @Param("deniedVillageIds") List<Long> deniedVillageIds,
            @Param("limit") int limit
    );
}
