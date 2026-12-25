package com.yunshangdongshi.task.domain;

import java.time.LocalDateTime;

public record AsyncTaskRecord(
        Long id,
        String taskNo,
        String taskType,
        String businessNo,
        Long organizationId,
        Long villageId,
        String payloadJson,
        int priority,
        String status,
        int maxAttempts,
        int attemptCount,
        LocalDateTime nextRunAt,
        String leaseWorker,
        String leaseToken,
        LocalDateTime leaseExpiresAt,
        String errorType,
        String lastError,
        String idempotencyKey,
        Long createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime startedAt,
        LocalDateTime completedAt
) {
}
