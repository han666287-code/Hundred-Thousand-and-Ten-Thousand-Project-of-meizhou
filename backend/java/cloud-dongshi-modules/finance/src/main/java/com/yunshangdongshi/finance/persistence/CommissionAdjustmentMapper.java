package com.yunshangdongshi.finance.persistence;

import com.yunshangdongshi.finance.domain.CommissionAdjustmentRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface CommissionAdjustmentMapper {
    @Insert("""
            INSERT IGNORE INTO commission_adjustment(
                adjustment_no, accrual_id, order_no, refund_no,
                adjustment_type, refund_amount, status
            ) VALUES (
                #{adjustmentNo}, #{accrualId}, #{orderNo}, #{refundNo},
                'REFUND', #{refundAmount}, 'PENDING_CONFIRMATION'
            )
            """)
    int insertPendingRefund(
            @Param("adjustmentNo") String adjustmentNo,
            @Param("accrualId") long accrualId,
            @Param("orderNo") String orderNo,
            @Param("refundNo") String refundNo,
            @Param("refundAmount") BigDecimal refundAmount
    );

    @Select("""
            SELECT id, adjustment_no, accrual_id, order_no, refund_no,
                   adjustment_type, refund_amount, base_reduction,
                   adjustment_amount, reason, status, confirmed_by,
                   confirm_reason, created_at, confirmed_at
            FROM commission_adjustment
            WHERE adjustment_no = #{adjustmentNo}
            """)
    CommissionAdjustmentRecord selectByAdjustmentNo(
            @Param("adjustmentNo") String adjustmentNo
    );

    @Select("""
            SELECT id, adjustment_no, accrual_id, order_no, refund_no,
                   adjustment_type, refund_amount, base_reduction,
                   adjustment_amount, reason, status, confirmed_by,
                   confirm_reason, created_at, confirmed_at
            FROM commission_adjustment
            WHERE order_no = #{orderNo} AND refund_no = #{refundNo}
              AND adjustment_type = 'REFUND'
            """)
    CommissionAdjustmentRecord selectRefundAdjustment(
            @Param("orderNo") String orderNo,
            @Param("refundNo") String refundNo
    );

    @Select("""
            SELECT id, adjustment_no, accrual_id, order_no, refund_no,
                   adjustment_type, refund_amount, base_reduction,
                   adjustment_amount, reason, status, confirmed_by,
                   confirm_reason, created_at, confirmed_at
            FROM commission_adjustment
            WHERE order_no = #{orderNo}
            ORDER BY id
            """)
    List<CommissionAdjustmentRecord> listByOrderNo(
            @Param("orderNo") String orderNo
    );

    @Select("""
            SELECT COALESCE(SUM(base_reduction), 0)
            FROM commission_adjustment
            WHERE accrual_id = #{accrualId} AND status = 'CONFIRMED'
            """)
    BigDecimal sumConfirmedBaseReduction(@Param("accrualId") long accrualId);

    @Update("""
            UPDATE commission_adjustment
            SET base_reduction = #{baseReduction},
                adjustment_amount = #{adjustmentAmount},
                reason = #{reason},
                status = 'CONFIRMED',
                confirmed_by = #{confirmedBy},
                confirm_reason = #{confirmReason},
                confirmed_at = CURRENT_TIMESTAMP(3)
            WHERE adjustment_no = #{adjustmentNo}
              AND status = 'PENDING_CONFIRMATION'
            """)
    int confirm(
            @Param("adjustmentNo") String adjustmentNo,
            @Param("baseReduction") BigDecimal baseReduction,
            @Param("adjustmentAmount") BigDecimal adjustmentAmount,
            @Param("reason") String reason,
            @Param("confirmedBy") long confirmedBy,
            @Param("confirmReason") String confirmReason
    );
}
