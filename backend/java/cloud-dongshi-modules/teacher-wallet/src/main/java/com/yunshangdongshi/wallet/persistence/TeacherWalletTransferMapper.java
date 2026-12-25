package com.yunshangdongshi.wallet.persistence;

import com.yunshangdongshi.wallet.domain.WalletTransferRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

public interface TeacherWalletTransferMapper {
    @Insert("""
            INSERT INTO teacher_wallet_transfer(
                transfer_no, migration_no, source_teacher_id, target_teacher_id,
                organization_id, amount, reason, status,
                out_ledger_no, in_ledger_no, operated_by
            ) VALUES (
                #{transferNo}, #{migrationNo}, #{sourceTeacherId}, #{targetTeacherId},
                #{organizationId}, #{amount}, #{reason}, 'COMPLETED',
                #{outLedgerNo}, #{inLedgerNo}, #{operatedBy}
            )
            """)
    int insert(
            @Param("transferNo") String transferNo,
            @Param("migrationNo") String migrationNo,
            @Param("sourceTeacherId") long sourceTeacherId,
            @Param("targetTeacherId") long targetTeacherId,
            @Param("organizationId") long organizationId,
            @Param("amount") BigDecimal amount,
            @Param("reason") String reason,
            @Param("outLedgerNo") String outLedgerNo,
            @Param("inLedgerNo") String inLedgerNo,
            @Param("operatedBy") long operatedBy
    );

    @Select("""
            SELECT id, transfer_no, migration_no, source_teacher_id, target_teacher_id,
                   organization_id, amount, reason, status,
                   out_ledger_no, in_ledger_no, operated_by, created_at
            FROM teacher_wallet_transfer
            WHERE migration_no = #{migrationNo}
            """)
    WalletTransferRecord selectByMigrationNo(
            @Param("migrationNo") String migrationNo
    );
}
