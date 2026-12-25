package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.persistence.PaymentMerchantMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class PaymentConfigurationService {
    private final PermissionService permissionService;
    private final PaymentMerchantMapper merchantMapper;
    private final String provider;

    public PaymentConfigurationService(
            PermissionService permissionService,
            PaymentMerchantMapper merchantMapper,
            @Value("${app.payment.provider:unavailable}") String provider
    ) {
        this.permissionService = permissionService;
        this.merchantMapper = merchantMapper;
        this.provider = provider;
    }

    public PaymentConfigStatus status(long operatorUserId) {
        permissionService.requireAccess(operatorUserId, "payment:manage", null, null, null);
        boolean sandbox = "sandbox".equals(provider);
        return new PaymentConfigStatus(
                provider,
                !"unavailable".equals(provider),
                false,
                sandbox ? "当前仅启用 Sandbox 测试支付渠道，真实支付未接入" : "支付渠道尚未配置，真实支付未接入",
                "GAP-006",
                merchantMapper.list(null).size(),
                true
        );
    }

    public record PaymentConfigStatus(
            String provider,
            boolean channelConfigured,
            boolean realPaymentEnabled,
            String message,
            String gapCode,
            int merchantConfigCount,
            boolean realMerchantActivationBlocked
    ) {
    }
}
