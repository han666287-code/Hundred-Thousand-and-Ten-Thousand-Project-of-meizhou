package com.yunshangdongshi.wallet.persistence;

import com.yunshangdongshi.wallet.domain.WalletIssueBatchRecord;
import com.yunshangdongshi.wallet.domain.WalletIssueItemRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface TeacherWalletBatchMapper {
    @Insert("""
            INSERT INTO teacher_wallet_issue_batch(
                batch_no, organization_id, idempotency_key, request_digest,
                reason, status, total_rows, valid_rows, invalid_rows, created_by
            ) VALUES (
                #{batch.batchNo}, #{batch.organizationId}, #{batch.idempotencyKey},
                #{batch.requestDigest}, #{batch.reason}, 'PREVIEWED',
                #{batch.totalRows}, #{batch.validRows}, #{batch.invalidRows},
                #{batch.createdBy}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "batch.id")
    int insertBatch(@Param("batch") WalletIssueBatchRecord batch);

    @Select("""
            SELECT id, batch_no, organization_id, idempotency_key, request_digest,
                   reason, status, total_rows, valid_rows, invalid_rows,
                   success_rows, failed_rows, created_by, confirmed_by,
                   created_at, confirmed_at
            FROM teacher_wallet_issue_batch
            WHERE idempotency_key = #{idempotencyKey}
            """)
    WalletIssueBatchRecord selectByIdempotency(
            @Param("idempotencyKey") String idempotencyKey
    );

    @Select("""
            SELECT id, batch_no, organization_id, idempotency_key, request_digest,
                   reason, status, total_rows, valid_rows, invalid_rows,
                   success_rows, failed_rows, created_by, confirmed_by,
                   created_at, confirmed_at
            FROM teacher_wallet_issue_batch
            WHERE batch_no = #{batchNo}
            """)
    WalletIssueBatchRecord selectByBatchNo(@Param("batchNo") String batchNo);

    @Insert("""
            INSERT INTO teacher_wallet_issue_item(
                batch_id, row_no, teacher_id, amount,
                validation_status, validation_code, validation_message,
                result_status
            ) VALUES (
                #{batchId}, #{rowNo}, #{teacherId}, #{amount},
                #{validationStatus}, #{validationCode}, #{validationMessage},
                #{resultStatus}
            )
            """)
    int insertItem(
            @Param("batchId") long batchId,
            @Param("rowNo") int rowNo,
            @Param("teacherId") Long teacherId,
            @Param("amount") BigDecimal amount,
            @Param("validationStatus") String validationStatus,
            @Param("validationCode") String validationCode,
            @Param("validationMessage") String validationMessage,
            @Param("resultStatus") String resultStatus
    );

    @Select("""
            SELECT id, batch_id, row_no, teacher_id, amount,
                   validation_status, validation_code, validation_message,
                   result_status, ledger_no, failure_reason
            FROM teacher_wallet_issue_item
            WHERE batch_id = #{batchId}
            ORDER BY row_no
            """)
    List<WalletIssueItemRecord> selectItems(@Param("batchId") long batchId);

    @Update("""
            UPDATE teacher_wallet_issue_batch
            SET status = 'PROCESSING', confirmed_by = #{userId},
                confirmed_at = CURRENT_TIMESTAMP(3)
            WHERE batch_no = #{batchNo} AND status = 'PREVIEWED'
            """)
    int claimBatch(
            @Param("batchNo") String batchNo,
            @Param("userId") long userId
    );

    @Update("""
            UPDATE teacher_wallet_issue_batch
            SET status = #{status}, success_rows = #{successRows},
                failed_rows = #{failedRows}
            WHERE id = #{batchId} AND status = 'PROCESSING'
            """)
    int completeBatch(
            @Param("batchId") long batchId,
            @Param("status") String status,
            @Param("successRows") int successRows,
            @Param("failedRows") int failedRows
    );

    @Update("""
            UPDATE teacher_wallet_issue_item
            SET result_status = #{resultStatus},
                ledger_no = #{ledgerNo},
                failure_reason = #{failureReason}
            WHERE id = #{itemId}
            """)
    int updateItemResult(
            @Param("itemId") long itemId,
            @Param("resultStatus") String resultStatus,
            @Param("ledgerNo") String ledgerNo,
            @Param("failureReason") String failureReason
    );
}
