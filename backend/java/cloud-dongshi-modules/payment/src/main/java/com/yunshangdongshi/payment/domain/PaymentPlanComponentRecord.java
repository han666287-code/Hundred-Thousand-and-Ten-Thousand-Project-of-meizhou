package com.yunshangdongshi.payment.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentPlanComponentRecord(
        Long id,
        String paymentPlanNo,
        int componentNo,
        String channelType,
        BigDecimal amount,
        String accountRef,
        Long merchantConfigId,
        String merchantConfigNo,
        String status,
        String externalTransactionNo,
        String resultSummary,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
