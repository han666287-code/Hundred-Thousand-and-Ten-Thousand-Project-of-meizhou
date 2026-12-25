package com.yunshangdongshi.finance.persistence;

import com.yunshangdongshi.finance.domain.CommissionMonthlyAccrualFact;
import com.yunshangdongshi.finance.domain.PaidOrderWithoutCommissionAccrual;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

public interface CommissionMonthlyReconciliationMapper {
    @Select("""
            <script>
            SELECT
                accrual.accrual_no,
                accrual.order_no,
                accrual.village_id,
                accrual.status AS accrual_status,
                accrual.commission_rate,
                accrual.product_wechat_amount,
                accrual.product_virtual_amount,
                accrual.commission_base,
                accrual.accrued_amount AS accrued_commission_amount,
                accrual.rounding_status,
                accrual.settlement_status,
                orders.payment_status AS order_payment_status,
                orders.paid_at AS order_paid_at,
                COALESCE(adjustments.confirmed_base_reduction, 0)
                    AS confirmed_base_reduction,
                COALESCE(adjustments.confirmed_adjustment_amount, 0)
                    AS confirmed_adjustment_amount,
                COALESCE(adjustments.pending_adjustment_count, 0)
                    AS pending_adjustment_count
            FROM commission_accrual accrual
            LEFT JOIN sales_order orders
              ON orders.order_no = accrual.order_no
            LEFT JOIN (
                SELECT
                    accrual_id,
                    SUM(CASE WHEN status = 'CONFIRMED'
                        THEN COALESCE(base_reduction, 0) ELSE 0 END)
                        AS confirmed_base_reduction,
                    SUM(CASE WHEN status = 'CONFIRMED'
                        THEN COALESCE(adjustment_amount, 0) ELSE 0 END)
                        AS confirmed_adjustment_amount,
                    SUM(CASE WHEN status = 'PENDING_CONFIRMATION'
                        THEN 1 ELSE 0 END) AS pending_adjustment_count
                FROM commission_adjustment
                GROUP BY accrual_id
            ) adjustments ON adjustments.accrual_id = accrual.id
            WHERE accrual.created_at &gt;= #{fromInclusive}
              AND accrual.created_at &lt; #{toExclusive}
              <choose>
                <when test="requestedVillageId != null">
                  AND accrual.village_id = #{requestedVillageId}
                </when>
                <when test="!allVillages">
                  AND accrual.village_id IN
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
                AND accrual.village_id NOT IN
                <foreach collection="deniedVillageIds"
                         item="villageId"
                         open="("
                         separator=","
                         close=")">
                  #{villageId}
                </foreach>
              </if>
            ORDER BY accrual.village_id, accrual.id
            </script>
            """)
    List<CommissionMonthlyAccrualFact> selectAccrualFacts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("requestedVillageId") Long requestedVillageId,
            @Param("allVillages") boolean allVillages,
            @Param("allowedVillageIds") List<Long> allowedVillageIds,
            @Param("deniedVillageIds") List<Long> deniedVillageIds
    );

    @Select("""
            <script>
            SELECT
                orders.order_no,
                orders.village_id,
                orders.paid_at,
                orders.paid_amount
            FROM sales_order orders
            LEFT JOIN commission_accrual accrual
              ON accrual.order_no = orders.order_no
            WHERE orders.paid_at &gt;= #{fromInclusive}
              AND orders.paid_at &lt; #{toExclusive}
              AND orders.paid_amount &gt; 0
              AND accrual.id IS NULL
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
            ORDER BY orders.village_id, orders.paid_at, orders.order_no
            </script>
            """)
    List<PaidOrderWithoutCommissionAccrual> selectPaidOrdersWithoutAccrual(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("requestedVillageId") Long requestedVillageId,
            @Param("allVillages") boolean allVillages,
            @Param("allowedVillageIds") List<Long> allowedVillageIds,
            @Param("deniedVillageIds") List<Long> deniedVillageIds
    );
}
