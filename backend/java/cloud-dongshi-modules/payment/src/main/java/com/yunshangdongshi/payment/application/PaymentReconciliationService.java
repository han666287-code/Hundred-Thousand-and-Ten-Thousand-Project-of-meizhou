package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.persistence.PaymentReconciliationMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class PaymentReconciliationService {
    private final PermissionService permissionService;
    private final PaymentReconciliationMapper mapper;

    public PaymentReconciliationService(
            PermissionService permissionService,
            PaymentReconciliationMapper mapper
    ) {
        this.permissionService = permissionService;
        this.mapper = mapper;
    }

    public ReconciliationOverview overview(long operatorUserId) {
        permissionService.requireAccess(
                operatorUserId, "payment:read", null, null, null
        );
        PaymentReconciliationMapper.ReconciliationFacts facts = mapper.selectFacts();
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
                false,
                "TASK-P4-005",
                "当前仅提供支付、退款和异常事实快照，不代表正式对账结论"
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
