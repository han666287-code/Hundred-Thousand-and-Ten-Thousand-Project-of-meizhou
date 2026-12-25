package com.yunshangdongshi.payment.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentPlatformReconciliationFact(
        String businessNo,
        String platformRecordNo,
        String channelRecordNo,
        String channel,
        String merchantConfigNo,
        BigDecimal amount,
        String status,
        LocalDateTime occurredAt
) {
}
