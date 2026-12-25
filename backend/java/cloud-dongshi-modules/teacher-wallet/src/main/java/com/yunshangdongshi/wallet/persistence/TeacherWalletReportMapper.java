package com.yunshangdongshi.wallet.persistence;

import com.yunshangdongshi.wallet.domain.WalletLedgerRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

public interface TeacherWalletReportMapper {
    @Select("""
            SELECT id, ledger_no, account_id, teacher_id, organization_id,
                   business_type, business_no, entry_type,
                   delta_available, delta_frozen,
                   available_before, available_after,
                   frozen_before, frozen_after,
                   reason, operator_user_id, occurred_at
            FROM teacher_wallet_ledger
            WHERE organization_id = #{organizationId}
              AND (#{teacherId} IS NULL OR teacher_id = #{teacherId})
              AND (#{businessType} IS NULL OR business_type = #{businessType})
              AND (#{entryType} IS NULL OR entry_type = #{entryType})
              AND (#{fromTime} IS NULL OR occurred_at >= #{fromTime})
              AND (#{toTime} IS NULL OR occurred_at < #{toTime})
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<WalletLedgerRecord> selectLedger(
            @Param("organizationId") long organizationId,
            @Param("teacherId") Long teacherId,
            @Param("businessType") String businessType,
            @Param("entryType") String entryType,
            @Param("fromTime") LocalDateTime fromTime,
            @Param("toTime") LocalDateTime toTime,
            @Param("limit") int limit
    );
}
