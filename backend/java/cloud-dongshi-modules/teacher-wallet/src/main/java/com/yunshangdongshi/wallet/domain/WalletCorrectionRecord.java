package com.yunshangdongshi.wallet.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WalletCorrectionRecord(
        Long id,
        String correctionNo,
        String idempotencyKey,
        String requestDigest,
        Long teacherId,
        Long organizationId,
        String direction,
        BigDecimal amount,
        String reason,
        String status,
        Long requestedBy,
        Long reviewedBy,
        String reviewReason,
        String ledgerNo,
        LocalDateTime createdAt,
        LocalDateTime reviewedAt
) {
}
