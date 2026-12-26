package com.yunshangdongshi.system.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.domain.ConfigRecord;
import com.yunshangdongshi.system.persistence.ConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ConfigService {
    private final ConfigMapper mapper;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public ConfigService(
            ConfigMapper mapper,
            PermissionService permissionService,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public List<ConfigRecord> list(long userId, String scopeType, Long scopeId) {
        PermissionServiceTarget target = target(scopeType, scopeId);
        permissionService.requireAccess(
                userId, "config:read", target.organizationId(), target.villageId(), null
        );
        return mapper.select(scopeType, scopeId);
    }

    public List<ConfigRecord> platformValues() {
        return mapper.select("PLATFORM", null);
    }

    @Transactional
    public void upsert(long userId, ConfigRecord input) {
        PermissionServiceTarget target = target(input.scopeType(), input.scopeId());
        permissionService.requireAccess(
                userId, "config:manage", target.organizationId(), target.villageId(), null
        );
        if (!List.of("STRING", "NUMBER", "BOOLEAN", "JSON").contains(input.configType())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "配置类型不合法");
        }
        Long storedScopeId = "PLATFORM".equals(input.scopeType()) ? 0L : input.scopeId();
        if (!"PLATFORM".equals(input.scopeType()) && storedScopeId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "配置范围编号不能为空");
        }
        String configKey = input.configKey().trim();
        validateSupportedConfig(input, storedScopeId, configKey);
        mapper.upsert(
                input.scopeType(),
                storedScopeId,
                configKey,
                input.configType(),
                input.configValue(),
                userId
        );
        auditService.record(
                userId, target.organizationId(), target.villageId(), "SYSTEM",
                "UPSERT_CONFIG", "CONFIG", configKey, "SUCCESS", input.scopeType()
        );
    }

    private PermissionServiceTarget target(String scopeType, Long scopeId) {
        return switch (scopeType) {
            case "PLATFORM" -> new PermissionServiceTarget(null, null);
            case "ORGANIZATION" -> new PermissionServiceTarget(scopeId, null);
            case "VILLAGE" -> new PermissionServiceTarget(null, scopeId);
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "配置范围不合法");
        };
    }

    private void validateSupportedConfig(
            ConfigRecord input,
            Long storedScopeId,
            String key
    ) {
        ConfigCatalog.SupportedConfig definition = ConfigCatalog.supported(key)
                .orElseThrow(() -> {
                    if (ConfigCatalog.reservedUnconfirmed(key)) {
                        return new BusinessException(
                                ErrorCode.CONFLICT,
                                "该配置项尚未确认，仅可保持为空或禁用"
                        );
                    }
                    return new BusinessException(
                            ErrorCode.BAD_REQUEST,
                            "配置项未登记"
                    );
                });
        if (!definition.scopeType().equals(input.scopeType())
                || !Long.valueOf(0L).equals(storedScopeId)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "配置项范围仅支持 PLATFORM"
            );
        }
        if (!definition.configType().equals(input.configType())) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "配置项类型必须为 " + definition.configType()
            );
        }
        if (input.configValue() == null || input.configValue().isBlank()) {
            return;
        }
        switch (key) {
            case "freight.flat_amount" -> validateFreightAmount(input.configValue());
            case "freight.delivery_scope" -> validateDeliveryScope(input.configValue());
            case "logistics.urge_interval_minutes" ->
                    validateUrgeInterval(input.configValue());
            default -> throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "配置项未登记"
            );
        }
    }

    private void validateFreightAmount(String value) {
        try {
            BigDecimal amount = new BigDecimal(value.trim());
            if (amount.signum() < 0 || amount.stripTrailingZeros().scale() > 2) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "运费金额必须为非负数且最多保留两位小数"
                );
            }
        } catch (NumberFormatException exception) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "运费金额配置不合法"
            );
        }
    }

    private void validateDeliveryScope(String value) {
        try {
            List<DeliveryRegionValue> regions = objectMapper.readValue(
                    value,
                    new TypeReference<List<DeliveryRegionValue>>() {
                    }
            );
            if (regions == null) {
                throw new IllegalArgumentException("scope is null");
            }
            for (DeliveryRegionValue region : regions) {
                if (region == null
                        || blank(region.province())
                        || blank(region.city())
                        || blank(region.district())) {
                    throw new IllegalArgumentException("incomplete region");
                }
            }
        } catch (Exception exception) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "配送范围必须为包含完整省、市、区县的 JSON 数组"
            );
        }
    }

    private void validateUrgeInterval(String value) {
        try {
            int minutes = Integer.parseInt(value.trim());
            if (minutes < 0) {
                throw new NumberFormatException("negative");
            }
        } catch (NumberFormatException exception) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "催件间隔必须为非负整数分钟"
            );
        }
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private record PermissionServiceTarget(Long organizationId, Long villageId) {
    }

    private record DeliveryRegionValue(
            String province,
            String city,
            String district
    ) {
    }
}
