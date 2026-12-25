package com.yunshangdongshi.task.domain;

import java.time.LocalDateTime;

public record AsyncTaskAttemptRecord(
        Long id,
        Long taskId,
        int attemptNo,
        String workerId,
        String leaseToken,
        String status,
        String errorType,
        String errorMessage,
        LocalDateTime startedAt,
        LocalDateTime finishedAt
) {
}
