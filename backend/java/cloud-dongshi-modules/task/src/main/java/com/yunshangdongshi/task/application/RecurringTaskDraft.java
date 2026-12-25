package com.yunshangdongshi.task.application;

import java.time.LocalDateTime;

public record RecurringTaskDraft(
        String taskType,
        String businessNo,
        String payloadJson,
        int priority,
        int maxAttempts,
        LocalDateTime nextRunAt,
        String idempotencyKey,
        Long organizationId,
        Long villageId
) {
}
