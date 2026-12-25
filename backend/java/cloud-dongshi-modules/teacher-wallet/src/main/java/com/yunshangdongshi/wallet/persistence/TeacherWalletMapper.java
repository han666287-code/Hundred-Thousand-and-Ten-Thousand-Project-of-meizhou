package com.yunshangdongshi.wallet.persistence;

import com.yunshangdongshi.wallet.domain.WalletAccountRecord;
import com.yunshangdongshi.wallet.domain.WalletLedgerRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface TeacherWalletMapper {
    @Insert("""
            INSERT IGNORE INTO teacher_wallet_account(
                account_no, teacher_id, organization_id, currency_code, status
            ) VALUES (
                #{accountNo}, #{teacherId}, #{organizationId}, 'VIRTUAL_CNY', 'ACTIVE'
            )
            """)
    int insertAccountIgnore(
            @Param("accountNo") String accountNo,
            @Param("teacherId") long teacherId,
            @Param("organizationId") long organizationId
    );

    @Select("""
            SELECT id, account_no, teacher_id, organization_id, currency_code,
                   available_balance, frozen_balance, version, status
            FROM teacher_wallet_account
            WHERE teacher_id = #{teacherId}
            """)
    WalletAccountRecord selectAccount(@Param("teacherId") long teacherId);

    @Select("""
            SELECT id, account_no, teacher_id, organization_id, currency_code,
                   available_balance, frozen_balance, version, status
            FROM teacher_wallet_account
            WHERE teacher_id = #{teacherId}
            FOR UPDATE
            """)
    WalletAccountRecord selectAccountForUpdate(@Param("teacherId") long teacherId);

    @Update("""
            UPDATE teacher_wallet_account
            SET available_balance = #{availableBalance},
                frozen_balance = #{frozenBalance},
                version = version + 1,
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{accountId} AND version = #{version}
            """)
    int updateBalance(
            @Param("accountId") long accountId,
            @Param("availableBalance") BigDecimal availableBalance,
            @Param("frozenBalance") BigDecimal frozenBalance,
            @Param("version") int version
    );

    @Insert("""
            INSERT INTO teacher_wallet_ledger(
                ledger_no, account_id, teacher_id, organization_id,
                business_type, business_no, entry_type,
                delta_available, delta_frozen,
                available_before, available_after,
                frozen_before, frozen_after,
                reason, operator_user_id
            ) VALUES (
                #{ledgerNo}, #{accountId}, #{teacherId}, #{organizationId},
                #{businessType}, #{businessNo}, #{entryType},
                #{deltaAvailable}, #{deltaFrozen},
                #{availableBefore}, #{availableAfter},
                #{frozenBefore}, #{frozenAfter},
                #{reason}, #{operatorUserId}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertLedger(WalletLedgerRecord record);

    @Select("""
            SELECT id, ledger_no, account_id, teacher_id, organization_id,
                   business_type, business_no, entry_type,
                   delta_available, delta_frozen,
                   available_before, available_after,
                   frozen_before, frozen_after,
                   reason, operator_user_id, occurred_at
            FROM teacher_wallet_ledger
            WHERE account_id = #{accountId}
              AND business_type = #{businessType}
              AND business_no = #{businessNo}
            ORDER BY id
            """)
    List<WalletLedgerRecord> selectReferenceEntries(
            @Param("accountId") long accountId,
            @Param("businessType") String businessType,
            @Param("businessNo") String businessNo
    );

    @Select("""
            SELECT id, ledger_no, account_id, teacher_id, organization_id,
                   business_type, business_no, entry_type,
                   delta_available, delta_frozen,
                   available_before, available_after,
                   frozen_before, frozen_after,
                   reason, operator_user_id, occurred_at
            FROM teacher_wallet_ledger
            WHERE teacher_id = #{teacherId}
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<WalletLedgerRecord> selectLedger(
            @Param("teacherId") long teacherId,
            @Param("limit") int limit
    );

    @Select("""
            SELECT COALESCE(SUM(delta_available), 0) AS available_sum,
                   COALESCE(SUM(delta_frozen), 0) AS frozen_sum,
                   COUNT(*) AS entry_count
            FROM teacher_wallet_ledger
            WHERE account_id = #{accountId}
            """)
    LedgerSummary selectLedgerSummary(@Param("accountId") long accountId);

    class LedgerSummary {
        private BigDecimal availableSum;
        private BigDecimal frozenSum;
        private long entryCount;

        public BigDecimal getAvailableSum() { return availableSum; }
        public void setAvailableSum(BigDecimal availableSum) { this.availableSum = availableSum; }
        public BigDecimal getFrozenSum() { return frozenSum; }
        public void setFrozenSum(BigDecimal frozenSum) { this.frozenSum = frozenSum; }
        public long getEntryCount() { return entryCount; }
        public void setEntryCount(long entryCount) { this.entryCount = entryCount; }
    }
}
