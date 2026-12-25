package com.yunshangdongshi.payment.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PaymentReconciliationItemRecord(
        Long id,
        String itemNo,
        Long batchId,
        String batchNo,
        LocalDate businessDate,
        String channel,
        String merchantConfigNo,
        String reconciliationType,
        String businessNo,
        String channelRecordNo,
        String platformRecordNo,
        BigDecimal channelAmount,
        BigDecimal platformAmount,
        String channelStatus,
        String platformStatus,
        String differenceType,
        String differenceSummary,
        String status,
        String resolution,
        Long resolvedBy,
        LocalDateTime resolvedAt,
        LocalDateTime createdAt
) {
}
