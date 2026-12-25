package com.yunshangdongshi.payment.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PaymentReconciliationBatchRecord(
        Long id,
        String batchNo,
        String batchType,
        LocalDate businessDate,
        String channel,
        String merchantConfigNo,
        String sourceType,
        String runKey,
        String sourceDigest,
        String platformDigest,
        String status,
        int channelPaymentCount,
        int platformPaymentCount,
        int matchedPaymentCount,
        int channelRefundCount,
        int platformRefundCount,
        int matchedRefundCount,
        int discrepancyCount,
        long operatorUserId,
        LocalDateTime createdAt,
        LocalDateTime completedAt
) {
}
