package com.yunshangdongshi.payment.persistence;

import com.yunshangdongshi.payment.domain.PaymentReconciliationBatchRecord;
import com.yunshangdongshi.payment.domain.PaymentReconciliationItemRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentReconciliationPersistenceMapper {
    @Insert("""
            INSERT INTO payment_reconciliation_batch(
                batch_no, batch_type, business_date, channel,
                merchant_config_no, source_type, run_key, source_digest,
                platform_digest, status, channel_payment_count,
                platform_payment_count, matched_payment_count,
                channel_refund_count, platform_refund_count,
                matched_refund_count, discrepancy_count, operator_user_id,
                completed_at
            ) VALUES (
                #{batchNo}, #{batchType}, #{businessDate}, #{channel},
                #{merchantConfigNo}, #{sourceType}, #{runKey}, #{sourceDigest},
                #{platformDigest}, #{status}, #{channelPaymentCount},
                #{platformPaymentCount}, #{matchedPaymentCount},
                #{channelRefundCount}, #{platformRefundCount},
                #{matchedRefundCount}, #{discrepancyCount}, #{operatorUserId},
                CURRENT_TIMESTAMP(3)
            )
            """)
    int insertBatch(PaymentReconciliationBatchRecord batch);

    @Select("""
            SELECT id, batch_no, batch_type, business_date, channel,
                   merchant_config_no, source_type, run_key, source_digest,
                   platform_digest, status, channel_payment_count,
                   platform_payment_count, matched_payment_count,
                   channel_refund_count, platform_refund_count,
                   matched_refund_count, discrepancy_count, operator_user_id,
                   created_at, completed_at
            FROM payment_reconciliation_batch
            WHERE run_key = #{runKey}
            """)
    PaymentReconciliationBatchRecord selectBatchByRunKey(
            @Param("runKey") String runKey
    );

    @Select("""
            SELECT id, batch_no, batch_type, business_date, channel,
                   merchant_config_no, source_type, run_key, source_digest,
                   platform_digest, status, channel_payment_count,
                   platform_payment_count, matched_payment_count,
                   channel_refund_count, platform_refund_count,
                   matched_refund_count, discrepancy_count, operator_user_id,
                   created_at, completed_at
            FROM payment_reconciliation_batch
            WHERE batch_no = #{batchNo}
            """)
    PaymentReconciliationBatchRecord selectBatchByNo(
            @Param("batchNo") String batchNo
    );

    @Insert("""
            INSERT INTO payment_reconciliation(
                item_no, batch_id, item_key, reconciliation_type,
                business_no, channel_record_no, platform_record_no,
                channel_amount, platform_amount, channel_status,
                platform_status, difference_type, difference_summary, status
            ) VALUES (
                #{itemNo}, #{batchId}, #{itemKey}, #{reconciliationType},
                #{businessNo}, #{channelRecordNo}, #{platformRecordNo},
                #{channelAmount}, #{platformAmount}, #{channelStatus},
                #{platformStatus}, #{differenceType}, #{differenceSummary},
                #{status}
            )
            """)
    int insertItem(
            @Param("itemNo") String itemNo,
            @Param("batchId") long batchId,
            @Param("itemKey") String itemKey,
            @Param("reconciliationType") String reconciliationType,
            @Param("businessNo") String businessNo,
            @Param("channelRecordNo") String channelRecordNo,
            @Param("platformRecordNo") String platformRecordNo,
            @Param("channelAmount") BigDecimal channelAmount,
            @Param("platformAmount") BigDecimal platformAmount,
            @Param("channelStatus") String channelStatus,
            @Param("platformStatus") String platformStatus,
            @Param("differenceType") String differenceType,
            @Param("differenceSummary") String differenceSummary,
            @Param("status") String status
    );

    @Select("""
            SELECT items.id, items.item_no, items.batch_id,
                   batches.batch_no, batches.business_date,
                   batches.channel, batches.merchant_config_no,
                   items.reconciliation_type, items.business_no,
                   items.channel_record_no, items.platform_record_no,
                   items.channel_amount, items.platform_amount,
                   items.channel_status, items.platform_status,
                   items.difference_type, items.difference_summary,
                   items.status, items.resolution, items.resolved_by,
                   items.resolved_at, items.created_at
            FROM payment_reconciliation items
            JOIN payment_reconciliation_batch batches
              ON batches.id = items.batch_id
            WHERE items.batch_id = #{batchId}
            ORDER BY items.id
            """)
    List<PaymentReconciliationItemRecord> selectItemsByBatchId(
            @Param("batchId") long batchId
    );

    @Select("""
            SELECT items.id, items.item_no, items.batch_id,
                   batches.batch_no, batches.business_date,
                   batches.channel, batches.merchant_config_no,
                   items.reconciliation_type, items.business_no,
                   items.channel_record_no, items.platform_record_no,
                   items.channel_amount, items.platform_amount,
                   items.channel_status, items.platform_status,
                   items.difference_type, items.difference_summary,
                   items.status, items.resolution, items.resolved_by,
                   items.resolved_at, items.created_at
            FROM payment_reconciliation items
            JOIN payment_reconciliation_batch batches
              ON batches.id = items.batch_id
            WHERE items.item_no = #{itemNo}
            """)
    PaymentReconciliationItemRecord selectItemByNo(
            @Param("itemNo") String itemNo
    );

    @Select("""
            SELECT items.id, items.item_no, items.batch_id,
                   batches.batch_no, batches.business_date,
                   batches.channel, batches.merchant_config_no,
                   items.reconciliation_type, items.business_no,
                   items.channel_record_no, items.platform_record_no,
                   items.channel_amount, items.platform_amount,
                   items.channel_status, items.platform_status,
                   items.difference_type, items.difference_summary,
                   items.status, items.resolution, items.resolved_by,
                   items.resolved_at, items.created_at
            FROM payment_reconciliation items
            JOIN payment_reconciliation_batch batches
              ON batches.id = items.batch_id
            WHERE items.item_no = #{itemNo}
            FOR UPDATE
            """)
    PaymentReconciliationItemRecord selectItemByNoForUpdate(
            @Param("itemNo") String itemNo
    );

    @Select("""
            <script>
            SELECT items.id, items.item_no, items.batch_id,
                   batches.batch_no, batches.business_date,
                   batches.channel, batches.merchant_config_no,
                   items.reconciliation_type, items.business_no,
                   items.channel_record_no, items.platform_record_no,
                   items.channel_amount, items.platform_amount,
                   items.channel_status, items.platform_status,
                   items.difference_type, items.difference_summary,
                   items.status, items.resolution, items.resolved_by,
                   items.resolved_at, items.created_at
            FROM payment_reconciliation items
            JOIN payment_reconciliation_batch batches
              ON batches.id = items.batch_id
            WHERE 1 = 1
              <if test="status != null">
                AND items.status = #{status}
              </if>
              <if test="reconciliationType != null">
                AND items.reconciliation_type = #{reconciliationType}
              </if>
            ORDER BY items.created_at DESC, items.id DESC
            LIMIT #{limit}
            </script>
            """)
    List<PaymentReconciliationItemRecord> selectQueue(
            @Param("status") String status,
            @Param("reconciliationType") String reconciliationType,
            @Param("limit") int limit
    );

    @Update("""
            UPDATE payment_reconciliation
            SET status = 'RESOLVED',
                resolution = #{resolution},
                resolved_by = #{resolvedBy},
                resolved_at = CURRENT_TIMESTAMP(3)
            WHERE item_no = #{itemNo} AND status = 'OPEN'
            """)
    int resolve(
            @Param("itemNo") String itemNo,
            @Param("resolution") String resolution,
            @Param("resolvedBy") long resolvedBy
    );
}
