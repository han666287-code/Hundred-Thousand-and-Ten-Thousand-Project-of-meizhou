package com.yunshangdongshi.payment.infrastructure.task;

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
        name = "app.worker.payment-timeout.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class PaymentTimeoutTaskPublisher
        implements RecurringTaskPublisher {
    private final long intervalMs;

    public PaymentTimeoutTaskPublisher(
            @Value("${app.worker.payment-timeout.interval-ms:60000}")
            long intervalMs
    ) {
        this.intervalMs = Math.max(intervalMs, 1000);
    }

    @Override
    public String taskType() {
        return PaymentTimeoutTaskHandler.TASK_TYPE;
    }

    @Override
    public Optional<RecurringTaskDraft> publishCandidate(
            LocalDateTime now
    ) {
        long epochMillis = now.toInstant(ZoneOffset.UTC).toEpochMilli();
        long slot = Math.floorDiv(epochMillis, intervalMs);
        return Optional.of(new RecurringTaskDraft(
                taskType(),
                "PTO-" + slot,
                null,
                40,
                3,
                now,
                "payment-timeout-" + slot,
                null,
                null
        ));
    }
}
