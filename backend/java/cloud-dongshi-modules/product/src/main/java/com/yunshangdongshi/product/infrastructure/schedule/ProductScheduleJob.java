package com.yunshangdongshi.product.infrastructure.schedule;

import com.yunshangdongshi.product.application.ProductScheduleService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Component
@ConditionalOnProperty(
        name = "app.product.schedule.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class ProductScheduleJob {
    private final ProductScheduleService scheduleService;

    public ProductScheduleJob(ProductScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @Scheduled(
            fixedDelayString = "${app.product.schedule.poll-interval-ms:60000}",
            initialDelayString = "${app.product.schedule.initial-delay-ms:60000}"
    )
    public void processDueSchedules() {
        scheduleService.processDue(LocalDateTime.now(ZoneOffset.UTC));
    }
}
