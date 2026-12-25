package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.persistence.PaymentReconciliationMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaymentReconciliationService {
    private final PermissionService permissionService;
    private final PaymentReconciliationMapper mapper;
    private final List<PaymentChannelStatementAdapter> adapters;

    public PaymentReconciliationService(
            PermissionService permissionService,
            PaymentReconciliationMapper mapper,
            List<PaymentChannelStatementAdapter> adapters
    ) {
        this.permissionService = permissionService;
        this.mapper = mapper;
        this.adapters = adapters;
    }

    public ReconciliationOverview overview(long operatorUserId) {
        permissionService.requireAccess(
                operatorUserId, "payment:read", null, null, null
        );
        PaymentReconciliationMapper.ReconciliationFacts facts = mapper.selectFacts();
        boolean formalEnabled = !adapters.isEmpty();
        return new ReconciliationOverview(
                facts.getGeneratedAt(),
                facts.getPaymentPlanTotal(),
                facts.getPaymentPaidCount(),
                facts.getPaidWechatAmount(),
                facts.getPaidVirtualCurrencyAmount(),
                facts.getRefundTotalCount(),
                facts.getRefundSuccessCount(),
                facts.getRefundSuccessAmount(),
                facts.getRefundOpenCount(),
                facts.getExceptionOpenCount(),
                formalEnabled,
                "GAP-006",
                formalEnabled
                        ? "正式日对账已对当前渠道适配器启用；真实支付渠道生产启用仍受 GAP-006 约束"
                        : "正式对账能力已建设但当前渠道未配置适配器；真实渠道仍受 GAP-006 约束"
        );
    }

    public record ReconciliationOverview(
            LocalDateTime generatedAt,
            long paymentPlanTotal,
            long paymentPaidCount,
            BigDecimal paidWechatAmount,
            BigDecimal paidVirtualCurrencyAmount,
            long refundTotalCount,
            long refundSuccessCount,
            BigDecimal refundSuccessAmount,
            long refundOpenCount,
            long exceptionOpenCount,
            boolean formalReconciliationEnabled,
            String nextTask,
            String message
    ) {
    }
}
