package com.yunshangdongshi.village.persistence;

import com.yunshangdongshi.village.domain.VillageOperationsMetrics;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

/**
 * Read-only cross-module projection for the village operations dashboard.
 */
public interface VillageOperationsMapper {
    @Select("""
            SELECT
                (SELECT COUNT(*)
                   FROM sales_order
                  WHERE village_id = #{villageId}
                    AND created_at >= #{fromInclusive}
                    AND created_at < #{toExclusive}) AS order_count,
                (SELECT COUNT(*)
                   FROM sales_order
                  WHERE village_id = #{villageId}
                    AND created_at >= #{fromInclusive}
                    AND created_at < #{toExclusive}
                    AND payment_status <> 'UNPAID') AS paid_order_count,
                (SELECT COALESCE(SUM(paid_amount), 0)
                   FROM sales_order
                  WHERE village_id = #{villageId}
                    AND created_at >= #{fromInclusive}
                    AND created_at < #{toExclusive}) AS paid_amount,
                (SELECT COUNT(*)
                   FROM sales_order
                  WHERE village_id = #{villageId}
                    AND payment_status IN ('PAID', 'PART_REFUNDED')
                    AND delivery_status = 'NOT_SHIPPED') AS pending_shipment_count,
                (SELECT COUNT(*)
                   FROM aftersale_case
                  WHERE village_id = #{villageId}
                    AND status IN ('PENDING', 'WAITING_SUPPLEMENT'))
                    AS pending_aftersale_count,
                (SELECT COUNT(*)
                   FROM logistics_exception
                  WHERE village_id = #{villageId}
                    AND status = 'OPEN') AS open_logistics_exception_count,
                (SELECT COUNT(*)
                   FROM logistics_urge
                  WHERE village_id = #{villageId}
                    AND status = 'PENDING') AS open_logistics_urge_count,
                (SELECT COUNT(*)
                   FROM inventory_stock
                  WHERE village_id = #{villageId}
                    AND warning_threshold IS NOT NULL
                    AND available_quantity <= warning_threshold)
                    AS inventory_warning_count,
                (SELECT COUNT(*)
                   FROM order_cancellation_request
                  WHERE village_id = #{villageId}
                    AND status = 'PENDING') AS pending_cancellation_count,
                (SELECT COUNT(*)
                   FROM village_manager_assignment
                  WHERE village_id = #{villageId}
                    AND status = 'ACTIVE'
                    AND effective_from <= #{now}
                    AND (effective_to IS NULL OR effective_to > #{now}))
                    AS active_manager_count
            """)
    VillageOperationsMetrics selectMetrics(
            @Param("villageId") long villageId,
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive,
            @Param("now") LocalDateTime now
    );
}
