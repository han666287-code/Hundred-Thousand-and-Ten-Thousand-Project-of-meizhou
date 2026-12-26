package com.yunshangdongshi.system.application;

import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.domain.ConfigRecord;
import com.yunshangdongshi.system.persistence.ConfigMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ConfigBoundaryService {
    private final PermissionService permissionService;
    private final ConfigMapper configMapper;
    private final Clock clock;
    private final String paymentProvider;
    private final boolean paymentReconciliationEnabled;
    private final String logisticsProvider;
    private final String storageEndpoint;

    public ConfigBoundaryService(
            PermissionService permissionService,
            ConfigMapper configMapper,
            Clock clock,
            @Value("${app.payment.provider:unavailable}") String paymentProvider,
            @Value("${app.worker.reconciliation.enabled:false}")
            boolean paymentReconciliationEnabled,
            @Value("${app.logistics.provider:unavailable}") String logisticsProvider,
            @Value("${app.storage.endpoint:}") String storageEndpoint
    ) {
        this.permissionService = permissionService;
        this.configMapper = configMapper;
        this.clock = clock;
        this.paymentProvider = paymentProvider;
        this.paymentReconciliationEnabled = paymentReconciliationEnabled;
        this.logisticsProvider = logisticsProvider;
        this.storageEndpoint = storageEndpoint;
    }

    public BoundaryView view(long operatorUserId) {
        permissionService.requireAccess(
                operatorUserId, "config:read", null, null, null
        );
        Map<String, ConfigRecord> configs = configMapper
                .select("PLATFORM", null)
                .stream()
                .collect(Collectors.toMap(
                        ConfigRecord::configKey,
                        Function.identity(),
                        (first, ignored) -> first
                ));
        List<BoundaryItem> items = new ArrayList<>();
        for (ConfigCatalog.SupportedConfig definition
                : ConfigCatalog.supportedConfigs()) {
            ConfigRecord config = configs.get(definition.configKey());
            boolean configured = config != null
                    && config.configValue() != null
                    && !config.configValue().isBlank();
            items.add(new BoundaryItem(
                    definition.domain(),
                    definition.gapCode(),
                    definition.name(),
                    definition.configKey(),
                    definition.configType(),
                    config == null ? null : config.configValue(),
                    config == null ? 0 : config.version(),
                    configured,
                    true,
                    true,
                    configured ? "CONFIGURED" : "NOT_CONFIGURED",
                    definition.boundaryMessage()
            ));
        }
        for (ConfigCatalog.UnconfirmedBoundary boundary
                : ConfigCatalog.unconfirmedBoundaries()) {
            items.add(new BoundaryItem(
                    boundary.domain(),
                    boundary.gapCode(),
                    boundary.name(),
                    null,
                    null,
                    null,
                    0,
                    false,
                    false,
                    false,
                    "DISABLED_UNCONFIRMED",
                    boundary.boundaryMessage()
            ));
        }
        return new BoundaryView(
                LocalDateTime.now(clock.withZone(ZoneOffset.UTC)),
                items,
                externalReadiness()
        );
    }

    private List<ExternalReadiness> externalReadiness() {
        boolean paymentConfigured = !"unavailable".equalsIgnoreCase(
                paymentProvider
        );
        boolean logisticsConfigured = !"unavailable".equalsIgnoreCase(
                logisticsProvider
        );
        boolean storageConfigured = storageEndpoint != null
                && !storageEndpoint.isBlank();
        return List.of(
                new ExternalReadiness(
                        "PAYMENT",
                        "GAP-006",
                        paymentProvider,
                        paymentConfigured,
                        false,
                        paymentConfigured ? "SANDBOX_OR_TEST_ONLY" : "DISABLED",
                        "真实支付和渠道对账未准入；Sandbox 结果不得视为真实收款"
                ),
                new ExternalReadiness(
                        "PAYMENT_RECONCILIATION_SCHEDULE",
                        "GAP-006",
                        paymentProvider,
                        paymentReconciliationEnabled,
                        false,
                        paymentReconciliationEnabled
                                ? "TEST_SCHEDULE_ONLY"
                                : "DISABLED",
                        "定时对账默认关闭；真实渠道生产启用仍需准入结论"
                ),
                new ExternalReadiness(
                        "LOGISTICS",
                        "GAP-015",
                        logisticsProvider,
                        logisticsConfigured,
                        false,
                        logisticsConfigured
                                ? "CONFIGURED_TEST_ONLY"
                                : "DISABLED",
                        "真实快递鸟生产凭据和生产启用仍需 GAP-015 关闭"
                ),
                new ExternalReadiness(
                        "OBJECT_STORAGE",
                        "GAP-015",
                        storageConfigured
                                ? "CONFIGURED_OBJECT_STORAGE"
                                : "UNAVAILABLE",
                        storageConfigured,
                        false,
                        storageConfigured
                                ? "CONFIGURED_TEST_ONLY"
                                : "DISABLED",
                        "当前可使用本地或测试对象存储；生产桶、区域和凭据仍需确认"
                ),
                new ExternalReadiness(
                        "AI_SERVICE",
                        "GAP-014",
                        "HEALTH_SKELETON_ONLY",
                        false,
                        false,
                        "DISABLED",
                        "Python 服务仅有健康骨架；真实模型供应商、额度和合规未确认"
                )
        );
    }

    public record BoundaryView(
            LocalDateTime generatedAt,
            List<BoundaryItem> items,
            List<ExternalReadiness> externalReadiness
    ) {
    }

    public record BoundaryItem(
            String domain,
            String gapCode,
            String name,
            String configKey,
            String configType,
            String configValue,
            int version,
            boolean configured,
            boolean executionEnabled,
            boolean editable,
            String status,
            String message
    ) {
    }

    public record ExternalReadiness(
            String domain,
            String gapCode,
            String provider,
            boolean configured,
            boolean productionEnabled,
            String status,
            String message
    ) {
    }
}
