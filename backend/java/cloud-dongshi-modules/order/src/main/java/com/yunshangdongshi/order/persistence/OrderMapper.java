package com.yunshangdongshi.order.persistence;

import com.yunshangdongshi.order.domain.OrderItemRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.order.domain.OrderStatusHistoryRecord;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.util.List;

public interface OrderMapper {
    @Insert("""
            INSERT INTO sales_order(
                order_no, user_id, village_id, total_amount, freight_amount, freight_rule_version,
                commission_rule_version_id, commission_rate, pay_amount,
                order_status, payment_status, delivery_status, receiver_name, receiver_mobile,
                receiver_province, receiver_city, receiver_district, receiver_address,
                buyer_remark, idempotency_key
            ) VALUES (
                #{orderNo}, #{userId}, #{villageId}, #{totalAmount}, #{freightAmount},
                #{freightRuleVersion}, #{commissionRuleVersionId}, #{commissionRate}, #{payAmount},
                'PENDING_PAYMENT', 'UNPAID', 'NOT_SHIPPED', #{receiverName}, #{receiverMobile},
                #{receiverProvince}, #{receiverCity}, #{receiverDistrict}, #{receiverAddress},
                #{buyerRemark}, #{idempotencyKey}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OrderRecord order);

    @Insert("""
            INSERT INTO sales_order_item(
                order_id, product_id, product_name, sale_price, quantity, subtotal
            ) VALUES (#{orderId}, #{productId}, #{productName}, #{salePrice}, #{quantity}, #{subtotal})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertItem(OrderItemRecord item);

    @Insert("""
            INSERT INTO order_status_history(
                order_id, from_status, to_status, event_type,
                business_no, operator_user_id, reason
            ) VALUES (
                #{orderId}, #{fromStatus}, #{toStatus}, #{eventType},
                #{businessNo}, #{operatorId}, #{reason}
            )
            """)
    int history(@Param("orderId") long orderId,
                @Param("fromStatus") String fromStatus,
                @Param("toStatus") String toStatus,
                @Param("eventType") String eventType, @Param("businessNo") String businessNo,
                @Param("operatorId") Long operatorId, @Param("reason") String reason);

    @Select("""
            SELECT id, order_id, from_status, to_status, event_type, business_no,
                   operator_user_id, reason, created_at
            FROM order_status_history
            WHERE order_id = #{orderId}
            ORDER BY id
            """)
    List<OrderStatusHistoryRecord> selectHistory(@Param("orderId") long orderId);

    @Select("""
            SELECT id, order_no, user_id, village_id, total_amount, freight_amount, pay_amount,
                   freight_rule_version, commission_rule_version_id, commission_rate,
                   paid_amount, refunded_amount, order_status, payment_status, delivery_status,
                   receiver_name, receiver_mobile, receiver_province, receiver_city,
                   receiver_district, receiver_address, buyer_remark
            FROM sales_order WHERE order_no = #{orderNo}
            """)
    OrderRecord selectByOrderNo(@Param("orderNo") String orderNo);

    @Select("""
            SELECT id, order_no, user_id, village_id, total_amount, freight_amount, pay_amount,
                   freight_rule_version, commission_rule_version_id, commission_rate,
                   paid_amount, refunded_amount, order_status, payment_status, delivery_status,
                   receiver_name, receiver_mobile, receiver_province, receiver_city,
                   receiver_district, receiver_address, buyer_remark
            FROM sales_order WHERE order_no = #{orderNo}
            FOR UPDATE
            """)
    OrderRecord selectByOrderNoForUpdate(@Param("orderNo") String orderNo);

    @Select("""
            SELECT id, order_no, user_id, village_id, total_amount, freight_amount, pay_amount,
                   freight_rule_version, commission_rule_version_id, commission_rate,
                   paid_amount, refunded_amount, order_status, payment_status, delivery_status,
                   receiver_name, receiver_mobile, receiver_province, receiver_city,
                   receiver_district, receiver_address, buyer_remark
            FROM sales_order WHERE user_id = #{userId} AND idempotency_key = #{idempotencyKey}
            """)
    OrderRecord selectByIdempotency(@Param("userId") long userId, @Param("idempotencyKey") String key);

    @Select("""
            SELECT id, order_id, product_id, product_name, sale_price, quantity, subtotal
            FROM sales_order_item WHERE order_id = #{orderId} ORDER BY id
            """)
    List<OrderItemRecord> selectItems(@Param("orderId") long orderId);
    @Select("""
            SELECT id, order_id, product_id, product_name, sale_price, quantity, subtotal
            FROM sales_order_item WHERE id = #{itemId} AND order_id = #{orderId}
            """)
    OrderItemRecord selectItem(@Param("orderId") long orderId, @Param("itemId") long itemId);

    @Select("""
            SELECT id, order_no, user_id, village_id, total_amount, freight_amount, pay_amount,
                   freight_rule_version, commission_rule_version_id, commission_rate,
                   paid_amount, refunded_amount, order_status, payment_status, delivery_status,
                   receiver_name, receiver_mobile, receiver_province, receiver_city,
                   receiver_district, receiver_address, buyer_remark
            FROM sales_order WHERE user_id = #{userId}
            ORDER BY id DESC LIMIT #{limit}
            """)
    List<OrderRecord> selectUserOrders(@Param("userId") long userId, @Param("limit") int limit);

    @Update("""
            UPDATE sales_order
            SET order_status = 'PAID', payment_status = 'PAID', paid_amount = #{amount},
                paid_at = CURRENT_TIMESTAMP
            WHERE order_no = #{orderNo}
              AND order_status = 'PENDING_PAYMENT'
              AND payment_status = 'UNPAID'
            """)
    int markPaid(@Param("orderNo") String orderNo, @Param("amount") BigDecimal amount);

    @Update("""
            UPDATE sales_order
            SET delivery_status = 'SHIPPED'
            WHERE order_no = #{orderNo}
              AND delivery_status = 'NOT_SHIPPED'
              AND payment_status IN ('PAID', 'PART_REFUNDED')
            """)
    int markShipped(@Param("orderNo") String orderNo);

    @Update("""
            UPDATE sales_order
            SET delivery_status = 'DELIVERED', order_status = 'COMPLETED',
                completed_at = CURRENT_TIMESTAMP
            WHERE order_no = #{orderNo}
              AND delivery_status = 'SHIPPED'
              AND payment_status <> 'UNPAID'
            """)
    int markDelivered(@Param("orderNo") String orderNo);
    @Update("""
            UPDATE sales_order
            SET order_status = 'CANCELLED', cancelled_at = CURRENT_TIMESTAMP
            WHERE order_no = #{orderNo}
              AND order_status = 'PENDING_PAYMENT'
              AND payment_status = 'UNPAID'
            """)
    int markCancelled(@Param("orderNo") String orderNo);

    @Update("""
            UPDATE sales_order
            SET order_status = 'CANCELLED', cancelled_at = CURRENT_TIMESTAMP
            WHERE order_no = #{orderNo}
              AND order_status = 'PAID'
              AND payment_status = 'REFUNDED'
              AND delivery_status = 'NOT_SHIPPED'
              AND refunded_amount = paid_amount
            """)
    int markCancelledAfterPaid(@Param("orderNo") String orderNo);

    @Update("""
            UPDATE sales_order
            SET receiver_name = #{receiverName},
                receiver_mobile = #{receiverMobile},
                receiver_province = #{province},
                receiver_city = #{city},
                receiver_district = #{district},
                receiver_address = #{address}
            WHERE order_no = #{orderNo}
              AND order_status = 'PAID'
              AND payment_status = 'PAID'
              AND delivery_status = 'NOT_SHIPPED'
            """)
    int updateShippingAddress(
            @Param("orderNo") String orderNo,
            @Param("receiverName") String receiverName,
            @Param("receiverMobile") String receiverMobile,
            @Param("province") String province,
            @Param("city") String city,
            @Param("district") String district,
            @Param("address") String address
    );

    @Update("""
            UPDATE sales_order
            SET payment_status = CASE
                    WHEN refunded_amount + #{amount} >= paid_amount THEN 'REFUNDED'
                    ELSE 'PART_REFUNDED'
                END,
                refunded_amount = refunded_amount + #{amount}
            WHERE order_no = #{orderNo}
            """)
    int addRefunded(@Param("orderNo") String orderNo, @Param("amount") BigDecimal amount);
}


