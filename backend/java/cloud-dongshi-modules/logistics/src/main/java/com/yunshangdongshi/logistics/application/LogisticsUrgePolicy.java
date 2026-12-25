package com.yunshangdongshi.logistics.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.system.application.ConfigService;
import com.yunshangdongshi.system.domain.ConfigRecord;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class LogisticsUrgePolicy {
    private static final String INTERVAL_KEY = "logistics.urge_interval_minutes";

    private final ConfigService configService;

    public LogisticsUrgePolicy(ConfigService configService) {
        this.configService = configService;
    }

    public UrgeInterval current() {
        ConfigRecord config = configService.platformValues().stream()
                .filter(record -> INTERVAL_KEY.equals(record.configKey()))
                .findFirst()
                .orElse(null);
        if (config == null || config.configValue() == null
                || config.configValue().isBlank()) {
            return new UrgeInterval(false, 0);
        }
        if (!"NUMBER".equals(config.configType())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "催件间隔配置类型必须为 NUMBER"
            );
        }
        try {
            int minutes = Integer.parseInt(config.configValue().trim());
            if (minutes < 0) {
                throw new BusinessException(
                        ErrorCode.CONFLICT, "催件间隔不能为负数"
                );
            }
            return new UrgeInterval(true, minutes);
        } catch (NumberFormatException exception) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "催件间隔配置必须为非负整数分钟"
            );
        }
    }

    public void assertAllowed(LocalDateTime latestUrgeAt, LocalDateTime now) {
        UrgeInterval interval = current();
        if (!interval.configured() || interval.minutes() == 0 || latestUrgeAt == null) {
            return;
        }
        LocalDateTime nextAllowedAt = latestUrgeAt.plusMinutes(interval.minutes());
        if (nextAllowedAt.isAfter(now)) {
            long seconds = Math.max(
                    1, Duration.between(now, nextAllowedAt).getSeconds()
            );
            long remainingMinutes = (seconds + 59) / 60;
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "催件过于频繁，请 " + remainingMinutes + " 分钟后重试"
            );
        }
    }

    public record UrgeInterval(boolean configured, int minutes) {
    }
}
