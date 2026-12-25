package com.yunshangdongshi.order.persistence;

import com.yunshangdongshi.order.domain.OrderCancellationRequestRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface OrderCancellationMapper {
    @Insert("""
            INSERT INTO order_cancellation_request(
                request_no, order_no, user_id, village_id, reason,
                idempotency_key, status
            ) VALUES (
                #{requestNo}, #{orderNo}, #{userId}, #{villageId}, #{reason},
                #{idempotencyKey}, 'PENDING'
            )
            """)
    int insert(
            @Param("requestNo") String requestNo,
            @Param("orderNo") String orderNo,
            @Param("userId") long userId,
            @Param("villageId") long villageId,
            @Param("reason") String reason,
            @Param("idempotencyKey") String idempotencyKey
    );

    @Select("""
            SELECT id, request_no, order_no, user_id, village_id, reason,
                   idempotency_key, status, handled_by, handled_at, handling_note,
                   created_at, updated_at
            FROM order_cancellation_request
            WHERE user_id = #{userId} AND idempotency_key = #{idempotencyKey}
            """)
    OrderCancellationRequestRecord selectByIdempotency(
            @Param("userId") long userId,
            @Param("idempotencyKey") String idempotencyKey
    );

    @Select("""
            SELECT COUNT(*)
            FROM order_cancellation_request
            WHERE order_no = #{orderNo} AND status = 'PENDING'
            """)
    int countPending(@Param("orderNo") String orderNo);

    @Select("""
            SELECT id, request_no, order_no, user_id, village_id, reason,
                   idempotency_key, status, handled_by, handled_at, handling_note,
                   created_at, updated_at
            FROM order_cancellation_request
            WHERE request_no = #{requestNo}
            FOR UPDATE
            """)
    OrderCancellationRequestRecord selectForUpdate(@Param("requestNo") String requestNo);

    @Select("""
            SELECT id, request_no, order_no, user_id, village_id, reason,
                   idempotency_key, status, handled_by, handled_at, handling_note,
                   created_at, updated_at
            FROM order_cancellation_request
            WHERE request_no = #{requestNo}
            """)
    OrderCancellationRequestRecord selectByRequestNo(@Param("requestNo") String requestNo);

    @Select("""
            SELECT id, request_no, order_no, user_id, village_id, reason,
                   idempotency_key, status, handled_by, handled_at, handling_note,
                   created_at, updated_at
            FROM order_cancellation_request
            WHERE order_no = #{orderNo}
            ORDER BY id DESC
            """)
    List<OrderCancellationRequestRecord> listByOrderNo(@Param("orderNo") String orderNo);

    @Select("""
            <script>
            SELECT id, request_no, order_no, user_id, village_id, reason,
                   idempotency_key, status, handled_by, handled_at, handling_note,
                   created_at, updated_at
            FROM order_cancellation_request
            WHERE 1 = 1
              <if test="status != null">AND status = #{status}</if>
              <if test="villageId != null">AND village_id = #{villageId}</if>
              <if test="villageId == null and villageIds != null">
                AND village_id IN
                <foreach collection="villageIds" item="id" open="(" separator="," close=")">
                  #{id}
                </foreach>
              </if>
              <if test="excludedVillageIds != null and excludedVillageIds.size() > 0">
                AND village_id NOT IN
                <foreach collection="excludedVillageIds" item="id" open="(" separator="," close=")">
                  #{id}
                </foreach>
              </if>
            ORDER BY id DESC
            LIMIT #{limit}
            </script>
            """)
    List<OrderCancellationRequestRecord> listForAdmin(
            @Param("villageId") Long villageId,
            @Param("villageIds") List<Long> villageIds,
            @Param("excludedVillageIds") List<Long> excludedVillageIds,
            @Param("status") String status,
            @Param("limit") int limit
    );

    @Update("""
            UPDATE order_cancellation_request
            SET status = 'APPROVED',
                handled_by = #{handledBy},
                handled_at = CURRENT_TIMESTAMP,
                handling_note = #{handlingNote}
            WHERE request_no = #{requestNo} AND status = 'PENDING'
            """)
    int approve(
            @Param("requestNo") String requestNo,
            @Param("handledBy") long handledBy,
            @Param("handlingNote") String handlingNote
    );

    @Update("""
            UPDATE order_cancellation_request
            SET status = 'REJECTED',
                handled_by = #{handledBy},
                handled_at = CURRENT_TIMESTAMP,
                handling_note = #{handlingNote}
            WHERE request_no = #{requestNo} AND status = 'PENDING'
            """)
    int reject(
            @Param("requestNo") String requestNo,
            @Param("handledBy") long handledBy,
            @Param("handlingNote") String handlingNote
    );
}
