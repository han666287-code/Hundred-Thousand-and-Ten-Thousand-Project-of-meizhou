package com.yunshangdongshi.finance.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CommissionAdjustmentRecord(
        Long id,
        String adjustmentNo,
        Long accrualId,
        String orderNo,
        String refundNo,
        String adjustmentType,
        BigDecimal refundAmount,
        BigDecimal baseReduction,
        BigDecimal adjustmentAmount,
        String reason,
        String status,
        Long confirmedBy,
        String confirmReason,
        LocalDateTime createdAt,
        LocalDateTime confirmedAt
) {
}
