package com.yunshangdongshi.system.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.task.application.AsyncTaskHandler;
import com.yunshangdongshi.task.application.TaskExecutionException;
import com.yunshangdongshi.task.application.TaskFailureCategory;
import com.yunshangdongshi.task.domain.AsyncTaskRecord;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Component
public class SubscriptionMessageTaskHandler implements AsyncTaskHandler {
    private final SubscriptionMessageDeliveryService deliveryService;
    private final ObjectMapper objectMapper;

    public SubscriptionMessageTaskHandler(
            SubscriptionMessageDeliveryService deliveryService,
            ObjectMapper objectMapper
    ) {
        this.deliveryService = deliveryService;
        this.objectMapper = objectMapper;
    }

    @Override
    public String taskType() {
        return SubscriptionMessageDeliveryService.TASK_TYPE;
    }

    @Override
    public String handle(AsyncTaskRecord task) {
        String deliveryNo = deliveryNo(task.payloadJson());
        boolean finalAttempt = task.attemptCount() >= task.maxAttempts();
        try {
            var delivery = deliveryService.attemptDelivery(
                    deliveryNo,
                    finalAttempt
            );
            return "deliveryNo=" + delivery.getDeliveryNo()
                    + ";status=" + delivery.getStatus();
        } catch (SubscriptionDeliveryException exception) {
            throw new TaskExecutionException(
                    exception.retryable()
                            ? TaskFailureCategory.RETRYABLE
                            : TaskFailureCategory.NON_RETRYABLE,
                    exception.errorCode(),
                    exception.getMessage(),
                    exception
            );
        } catch (BusinessException exception) {
            throw new TaskExecutionException(
                    TaskFailureCategory.NON_RETRYABLE,
                    exception.errorCode().code(),
                    exception.getMessage(),
                    exception
            );
        }
    }

    private String deliveryNo(String payloadJson) {
        try {
            Map<?, ?> payload = objectMapper.readValue(
                    payloadJson,
                    Map.class
            );
            Object value = payload.get("deliveryNo");
            if (value == null || value.toString().isBlank()) {
                throw new IllegalArgumentException("missing deliveryNo");
            }
            return value.toString();
        } catch (RuntimeException exception) {
            throw new TaskExecutionException(
                    TaskFailureCategory.NON_RETRYABLE,
                    "INVALID_TASK_PAYLOAD",
                    "订阅消息任务载荷不合法",
                    exception
            );
        }
    }
}
