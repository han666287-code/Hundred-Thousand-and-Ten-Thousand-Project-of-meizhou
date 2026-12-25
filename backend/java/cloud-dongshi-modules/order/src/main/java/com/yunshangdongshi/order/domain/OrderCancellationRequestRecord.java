package com.yunshangdongshi.order.domain;

import java.time.LocalDateTime;

public record OrderCancellationRequestRecord(
        Long id,
        String requestNo,
        String orderNo,
        Long userId,
        Long villageId,
        String reason,
        String idempotencyKey,
        String status,
        Long handledBy,
        LocalDateTime handledAt,
        String handlingNote,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
