package com.yunshangdongshi.payment.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RefundTransactionRecord(
        Long id,
        String attemptNo,
        String refundNo,
        String channel,
        String merchantConfigNo,
        String channelRefundNo,
        BigDecimal amount,
        String status,
        String resultMessage,
        LocalDateTime requestedAt,
        LocalDateTime resultAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
