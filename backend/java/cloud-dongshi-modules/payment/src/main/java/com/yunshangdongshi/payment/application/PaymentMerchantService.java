package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.domain.PaymentMerchantRecord;
import com.yunshangdongshi.payment.persistence.PaymentMerchantMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentMerchantService {
    private final PaymentMerchantMapper mapper;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final String provider;

    public PaymentMerchantService(
            PaymentMerchantMapper mapper,
            PermissionService permissionService,
            AuditService auditService,
            @Value("${app.payment.provider:unavailable}") String provider
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.auditService = auditService;
        this.provider = provider;
    }

    @Transactional
    public PaymentMerchantRecord registerDraft(long operatorUserId, MerchantCommand command) {
        if (command == null || !"WECHAT".equals(command.channel())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "V1.0 仅登记微信支付商户");
        }
        if (!"SERVICE_PROVIDER".equals(command.providerMode())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商户模式必须为服务商模式");
        }
        if (!"VILLAGE".equals(command.scopeType()) || command.scopeId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "真实收款配置必须绑定唯一村庄");
        }
        permissionService.requireAccess(
                operatorUserId, "payment:config:manage", null, command.scopeId(), null
        );
        String serviceProviderId = required(command.serviceProviderId(), "服务商标识", 128);
        String merchantId = optional(command.merchantId(), "商户标识", 128);
        String subMerchantId = required(command.subMerchantId(), "二级商户标识", 128);
        String appId = required(command.appId(), "应用标识", 128);
        String legalEntity = required(command.legalEntityName(), "经营主体", 200);
        String credentialRef = required(command.credentialRef(), "凭证引用", 255);
        String credentialVersion = optional(command.credentialVersion(), "凭证版本", 64);
        String reason = required(command.reason(), "变更原因", 500);
        int version = mapper.selectMaxVersion("WECHAT", "VILLAGE", command.scopeId()) + 1;
        String configNo = "PMC-" + UUID.randomUUID();
        LocalDateTime effectiveFrom = LocalDateTime.now(ZoneOffset.UTC);
        mapper.insert(
                configNo,
                "WECHAT",
                "SERVICE_PROVIDER",
                serviceProviderId,
                merchantId,
                subMerchantId,
                appId,
                legalEntity,
                "VILLAGE",
                command.scopeId(),
                credentialRef,
                credentialVersion,
                effectiveFrom,
                command.effectiveTo(),
                version,
                operatorUserId
        );
        auditService.record(
                operatorUserId,
                null,
                command.scopeId(),
                "PAYMENT",
                "REGISTER_MERCHANT_DRAFT",
                "PAYMENT_MERCHANT",
                configNo,
                "SUCCESS",
                reason
        );
        return mapper.selectByConfigNo(configNo);
    }

    public List<PaymentMerchantRecord> list(long operatorUserId, Long villageId) {
        if (villageId == null) {
            permissionService.requireAccess(
                    operatorUserId, "payment:read", null, null, null
            );
        } else {
            permissionService.requireAccess(
                    operatorUserId, "payment:read", null, villageId, null
            );
        }
        return mapper.list(villageId);
    }

    public PaymentMerchantRecord resolveForOrder(long villageId) {
        if ("sandbox".equals(provider)) {
            return sandboxMerchant();
        }
        if ("unavailable".equals(provider)) {
            throw new BusinessException(ErrorCode.CONFLICT, "支付渠道尚未配置");
        }
        PaymentMerchantRecord config = mapper.selectActiveVillageConfig(villageId);
        if (config == null) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "当前村庄真实支付商户配置尚未启用"
            );
        }
        return config;
    }

    private PaymentMerchantRecord sandboxMerchant() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        return new PaymentMerchantRecord(
                null,
                "SANDBOX-MERCHANT",
                "WECHAT",
                "SANDBOX",
                "SANDBOX-SP",
                "SANDBOX-MCH",
                "SANDBOX-SUB-MCH",
                "sandbox-app",
                "沙箱测试商户（非真实）",
                "SANDBOX",
                0L,
                "sandbox://no-real-credential",
                "1",
                "SANDBOX",
                now.minusDays(1),
                null,
                1,
                0L,
                now,
                now
        );
    }

    private String required(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "不能为空");
        }
        return truncateCheck(value.trim(), fieldName, maxLength);
    }

    private String optional(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return truncateCheck(value.trim(), fieldName, maxLength);
    }

    private String truncateCheck(String value, String fieldName, int maxLength) {
        if (value.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "过长");
        }
        return value;
    }

    public record MerchantCommand(
            String channel,
            String providerMode,
            String serviceProviderId,
            String merchantId,
            String subMerchantId,
            String appId,
            String legalEntityName,
            String scopeType,
            Long scopeId,
            String credentialRef,
            String credentialVersion,
            LocalDateTime effectiveTo,
            String reason
    ) {
    }
}
