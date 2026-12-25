package com.yunshangdongshi.payment.infrastructure.task;

import com.yunshangdongshi.task.application.RecurringTaskDraft;
import com.yunshangdongshi.task.application.RecurringTaskPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

@Component
@ConditionalOnProperty(
        name = "app.worker.reconciliation.enabled",
        havingValue = "true"
)
public class PaymentReconciliationTaskPublisher
        implements RecurringTaskPublisher {
    private final ObjectMapper objectMapper;
    private final String channel;
    private final String merchantConfigNo;
    private final LocalTime runAt;

    public PaymentReconciliationTaskPublisher(
            ObjectMapper objectMapper,
            @Value("${app.worker.reconciliation.channel:WECHAT_SANDBOX}")
            String channel,
            @Value("${app.worker.reconciliation.run-at:02:00}")
            String runAt,
            @Value("${app.worker.reconciliation.merchant-config-no:}")
            String merchantConfigNo
    ) {
        this.objectMapper = objectMapper;
        this.channel = channel.trim().toUpperCase();
        this.runAt = LocalTime.parse(runAt.trim());
        this.merchantConfigNo = merchantConfigNo == null
                || merchantConfigNo.isBlank()
                ? null : merchantConfigNo.trim();
    }

    @Override
    public String taskType() {
        return PaymentReconciliationTaskHandler.TASK_TYPE;
    }

    @Override
    public Optional<RecurringTaskDraft> publishCandidate(
            LocalDateTime now
    ) {
        LocalDate businessDate = now.toLocalTime().isBefore(runAt)
                ? now.toLocalDate().minusDays(2)
                : now.toLocalDate().minusDays(1);
        String businessNo = "PRC-" + businessDate + "-" + channel;
        String payload;
        try {
            payload = objectMapper.writeValueAsString(
                    new PaymentReconciliationTaskHandler.Payload(
                            businessDate,
                            channel,
                            merchantConfigNo
                    )
            );
        } catch (RuntimeException exception) {
            throw new IllegalStateException(
                    "对账任务载荷序列化失败",
                    exception
            );
        }
        return Optional.of(new RecurringTaskDraft(
                taskType(),
                businessNo,
                payload,
                20,
                3,
                now,
                "payment-reconciliation-" + businessNo,
                null,
                null
        ));
    }
}
