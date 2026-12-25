package com.yunshangdongshi.wallet.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WalletTransferRecord(
        Long id,
        String transferNo,
        String migrationNo,
        Long sourceTeacherId,
        Long targetTeacherId,
        Long organizationId,
        BigDecimal amount,
        String reason,
        String status,
        String outLedgerNo,
        String inLedgerNo,
        Long operatedBy,
        LocalDateTime createdAt
) {
}
