package com.yunshangdongshi.product.infrastructure.schedule;

import com.yunshangdongshi.product.application.ProductScheduleService;
import com.yunshangdongshi.task.application.AsyncTaskHandler;
import com.yunshangdongshi.task.domain.AsyncTaskRecord;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

@Component
public class ProductScheduleTaskHandler implements AsyncTaskHandler {
    public static final String TASK_TYPE = "PRODUCT_SCHEDULE";

    private final ProductScheduleService scheduleService;
    private final Clock clock;

    public ProductScheduleTaskHandler(
            ProductScheduleService scheduleService,
            Clock clock
    ) {
        this.scheduleService = scheduleService;
        this.clock = clock;
    }

    @Override
    public String taskType() {
        return TASK_TYPE;
    }

    @Override
    public String handle(AsyncTaskRecord task) {
        LocalDateTime now = LocalDateTime.now(
                clock.withZone(ZoneOffset.UTC)
        ).truncatedTo(ChronoUnit.MILLIS);
        int processed = scheduleService.processDue(now);
        return "processed=" + processed;
    }
}
