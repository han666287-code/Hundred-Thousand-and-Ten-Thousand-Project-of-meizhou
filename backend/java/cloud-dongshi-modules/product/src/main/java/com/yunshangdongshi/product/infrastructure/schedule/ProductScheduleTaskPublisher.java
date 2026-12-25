package com.yunshangdongshi.product.infrastructure.schedule;

import com.yunshangdongshi.task.application.RecurringTaskDraft;
import com.yunshangdongshi.task.application.RecurringTaskPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Component
@ConditionalOnProperty(
        name = "app.product.schedule.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class ProductScheduleTaskPublisher implements RecurringTaskPublisher {
    private final long intervalMs;

    public ProductScheduleTaskPublisher(
            @Value("${app.product.schedule.poll-interval-ms:60000}")
            long intervalMs
    ) {
        this.intervalMs = Math.max(intervalMs, 1000);
    }

    @Override
    public String taskType() {
        return ProductScheduleTaskHandler.TASK_TYPE;
    }

    @Override
    public Optional<RecurringTaskDraft> publishCandidate(
            LocalDateTime now
    ) {
        long epochMillis = now.toInstant(ZoneOffset.UTC).toEpochMilli();
        long slot = Math.floorDiv(epochMillis, intervalMs);
        String businessNo = "POL-" + slot;
        String idempotencyKey = "product-schedule-" + slot;
        return Optional.of(new RecurringTaskDraft(
                taskType(),
                businessNo,
                null,
                50,
                3,
                now,
                idempotencyKey,
                null,
                null
        ));
    }
}
