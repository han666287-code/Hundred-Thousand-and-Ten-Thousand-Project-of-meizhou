package com.yunshangdongshi.logistics.application;

import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class LogisticsConfigurationService {
    private final PermissionService permissionService;
    private final LogisticsUrgePolicy urgePolicy;
    private final String provider;
    private final String endpoint;
    private final String eBusinessId;
    private final String apiKey;
    private final Duration timeout;

    public LogisticsConfigurationService(
            PermissionService permissionService,
            LogisticsUrgePolicy urgePolicy,
            @Value("${app.logistics.provider:unavailable}") String provider,
            @Value("${app.logistics.kdniao.endpoint:}") String endpoint,
            @Value("${app.logistics.kdniao.e-business-id:}") String eBusinessId,
            @Value("${app.logistics.kdniao.api-key:}") String apiKey,
            @Value("${app.logistics.kdniao.timeout:PT5S}") Duration timeout
    ) {
        this.permissionService = permissionService;
        this.urgePolicy = urgePolicy;
        this.provider = provider;
        this.endpoint = endpoint;
        this.eBusinessId = eBusinessId;
        this.apiKey = apiKey;
        this.timeout = timeout;
    }

    public LogisticsConfigStatus status(long operatorUserId, Long villageId) {
        permissionService.requireAccess(
                operatorUserId, "logistics:manage", null, villageId, null
        );
        LogisticsUrgePolicy.UrgeInterval interval = urgePolicy.current();
        boolean configured = !blank(endpoint) && !blank(eBusinessId) && !blank(apiKey)
                && timeout != null && !timeout.isZero() && !timeout.isNegative();
        boolean kdniao = "kdniao".equals(provider);
        boolean enabled = kdniao && configured;
        String message;
        if (enabled) {
            message = "快递鸟适配器已通过环境变量显式启用，生产准入仍受 GAP-015 约束";
        } else if (kdniao) {
            message = "快递鸟已选择但配置不完整，查询会被拒绝";
        } else {
            message = "物流查询适配器默认关闭，未启用真实快递鸟查询";
        }
        return new LogisticsConfigStatus(
                provider,
                configured,
                enabled,
                true,
                message,
                "GAP-015",
                interval.configured(),
                interval.configured() ? interval.minutes() : null
        );
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    public record LogisticsConfigStatus(
            String provider,
            boolean adapterConfigured,
            boolean providerEnabled,
            boolean productionActivationBlocked,
            String message,
            String gapCode,
            boolean urgeIntervalConfigured,
            Integer urgeIntervalMinutes
    ) {
    }
}
