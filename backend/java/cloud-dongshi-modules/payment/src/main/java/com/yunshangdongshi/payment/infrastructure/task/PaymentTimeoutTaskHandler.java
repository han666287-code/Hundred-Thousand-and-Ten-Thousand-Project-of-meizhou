package com.yunshangdongshi.payment.infrastructure.task;

import com.yunshangdongshi.payment.application.PaymentRecoveryService;
import com.yunshangdongshi.task.application.AsyncTaskHandler;
import com.yunshangdongshi.task.domain.AsyncTaskRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PaymentTimeoutTaskHandler implements AsyncTaskHandler {
    public static final String TASK_TYPE = "PAYMENT_TIMEOUT_VERIFY";

    private final PaymentRecoveryService recoveryService;
    private final int batchSize;

    public PaymentTimeoutTaskHandler(
            PaymentRecoveryService recoveryService,
            @Value("${app.worker.payment-timeout.batch-size:200}")
            int batchSize
    ) {
        this.recoveryService = recoveryService;
        this.batchSize = batchSize;
    }

    @Override
    public String taskType() {
        return TASK_TYPE;
    }

    @Override
    public String handle(AsyncTaskRecord task) {
        PaymentRecoveryService.RecoverySummary summary =
                recoveryService.verifyExpiredPaymentsSystem(
                        batchSize,
                        "Worker 定时核实超时支付"
                );
        return "checked=" + summary.checked()
                + ";recovered=" + summary.recovered()
                + ";closed=" + summary.closed()
                + ";pending=" + summary.pending()
                + ";unknown=" + summary.unknown()
                + ";skipped=" + summary.skipped();
    }
}
