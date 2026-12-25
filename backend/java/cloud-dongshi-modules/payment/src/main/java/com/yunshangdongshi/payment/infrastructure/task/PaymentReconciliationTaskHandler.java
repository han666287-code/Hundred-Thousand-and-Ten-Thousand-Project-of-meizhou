package com.yunshangdongshi.payment.infrastructure.task;

import com.yunshangdongshi.payment.application.DailyPaymentReconciliationService;
import com.yunshangdongshi.task.application.AsyncTaskHandler;
import com.yunshangdongshi.task.application.TaskExecutionException;
import com.yunshangdongshi.task.application.TaskFailureCategory;
import com.yunshangdongshi.task.domain.AsyncTaskRecord;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class PaymentReconciliationTaskHandler
        implements AsyncTaskHandler {
    public static final String TASK_TYPE = "DAILY_PAYMENT_RECONCILIATION";

    private final DailyPaymentReconciliationService reconciliationService;
    private final ObjectMapper objectMapper;

    public PaymentReconciliationTaskHandler(
            DailyPaymentReconciliationService reconciliationService,
            ObjectMapper objectMapper
    ) {
        this.reconciliationService = reconciliationService;
        this.objectMapper = objectMapper;
    }

    @Override
    public String taskType() {
        return TASK_TYPE;
    }

    @Override
    public String handle(AsyncTaskRecord task) {
        Payload payload;
        try {
            payload = objectMapper.readValue(
                    task.payloadJson(),
                    Payload.class
            );
        } catch (RuntimeException exception) {
            throw new TaskExecutionException(
                    TaskFailureCategory.NON_RETRYABLE,
                    "INVALID_PAYLOAD",
                    "对账任务载荷不合法",
                    exception
            );
        }
        var view = reconciliationService.runScheduled(
                new DailyPaymentReconciliationService.DailyRunRequest(
                        payload.businessDate(),
                        payload.channel(),
                        payload.merchantConfigNo()
                )
        );
        return "batchNo=" + view.batch().batchNo()
                + ";discrepancies=" + view.batch().discrepancyCount()
                + ";replayed=" + view.replayed();
    }

    public record Payload(
            java.time.LocalDate businessDate,
            String channel,
            String merchantConfigNo
    ) {
    }
}
