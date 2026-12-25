package com.yunshangdongshi.system.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.domain.ConfigRecord;
import com.yunshangdongshi.system.persistence.ConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ConfigService {
    private final ConfigMapper mapper;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public ConfigService(
            ConfigMapper mapper,
            PermissionService permissionService,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.auditService = auditService;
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
        mapper.upsert(
                input.scopeType(),
                storedScopeId,
                input.configKey(),
                input.configType(),
                input.configValue(),
                userId
        );
        auditService.record(
                userId, target.organizationId(), target.villageId(), "SYSTEM",
                "UPSERT_CONFIG", "CONFIG", input.configKey(), "SUCCESS", input.scopeType()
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

    private record PermissionServiceTarget(Long organizationId, Long villageId) {
    }
}
