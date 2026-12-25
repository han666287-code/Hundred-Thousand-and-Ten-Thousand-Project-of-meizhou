package com.yunshangdongshi.order.domain;

import java.time.LocalDateTime;

public record OrderStatusHistoryRecord(
        Long id,
        Long orderId,
        String fromStatus,
        String toStatus,
        String eventType,
        String businessNo,
        Long operatorUserId,
        String reason,
        LocalDateTime createdAt
) {
}
