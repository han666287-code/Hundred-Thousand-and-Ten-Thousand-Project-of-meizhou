package com.yunshangdongshi.wallet.persistence;

import com.yunshangdongshi.wallet.domain.WalletCorrectionRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface TeacherWalletCorrectionMapper {
    @Insert("""
            INSERT INTO teacher_wallet_correction(
                correction_no, idempotency_key, request_digest,
                teacher_id, organization_id, direction, amount, reason,
                status, requested_by
            ) VALUES (
                #{correctionNo}, #{idempotencyKey}, #{requestDigest},
                #{teacherId}, #{organizationId}, #{direction}, #{amount}, #{reason},
                'PENDING_REVIEW', #{requestedBy}
            )
            """)
    int insert(
            @Param("correctionNo") String correctionNo,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("requestDigest") String requestDigest,
            @Param("teacherId") long teacherId,
            @Param("organizationId") long organizationId,
            @Param("direction") String direction,
            @Param("amount") BigDecimal amount,
            @Param("reason") String reason,
            @Param("requestedBy") long requestedBy
    );

    @Select("""
            SELECT id, correction_no, idempotency_key, request_digest,
                   teacher_id, organization_id, direction, amount, reason,
                   status, requested_by, reviewed_by, review_reason,
                   ledger_no, created_at, reviewed_at
            FROM teacher_wallet_correction
            WHERE correction_no = #{correctionNo}
            """)
    WalletCorrectionRecord selectByCorrectionNo(
            @Param("correctionNo") String correctionNo
    );

    @Select("""
            SELECT id, correction_no, idempotency_key, request_digest,
                   teacher_id, organization_id, direction, amount, reason,
                   status, requested_by, reviewed_by, review_reason,
                   ledger_no, created_at, reviewed_at
            FROM teacher_wallet_correction
            WHERE idempotency_key = #{idempotencyKey}
            """)
    WalletCorrectionRecord selectByIdempotency(
            @Param("idempotencyKey") String idempotencyKey
    );

    @Select("""
            SELECT id, correction_no, idempotency_key, request_digest,
                   teacher_id, organization_id, direction, amount, reason,
                   status, requested_by, reviewed_by, review_reason,
                   ledger_no, created_at, reviewed_at
            FROM teacher_wallet_correction
            WHERE organization_id = #{organizationId}
              AND (#{teacherId} IS NULL OR teacher_id = #{teacherId})
              AND (#{status} IS NULL OR status = #{status})
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<WalletCorrectionRecord> list(
            @Param("organizationId") long organizationId,
            @Param("teacherId") Long teacherId,
            @Param("status") String status,
            @Param("limit") int limit
    );

    @Update("""
            UPDATE teacher_wallet_correction
            SET status = #{status}, reviewed_by = #{reviewedBy},
                review_reason = #{reviewReason}, ledger_no = #{ledgerNo},
                reviewed_at = CURRENT_TIMESTAMP(3)
            WHERE correction_no = #{correctionNo} AND status = 'PENDING_REVIEW'
            """)
    int review(
            @Param("correctionNo") String correctionNo,
            @Param("status") String status,
            @Param("reviewedBy") long reviewedBy,
            @Param("reviewReason") String reviewReason,
            @Param("ledgerNo") String ledgerNo
    );
}
