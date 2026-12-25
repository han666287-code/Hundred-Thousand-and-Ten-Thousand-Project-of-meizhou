package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class RefundAllocationService {
    public RefundAllocation allocate(
            BigDecimal requestedAmount,
            BigDecimal originalWechatAmount,
            BigDecimal originalVirtualAmount,
            BigDecimal refundedWechatAmount,
            BigDecimal refundedVirtualAmount
    ) {
        if (requestedAmount == null || requestedAmount.signum() <= 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "退款金额不合法");
        }
        BigDecimal remainingWechat = remaining(
                originalWechatAmount, refundedWechatAmount
        );
        BigDecimal remainingVirtual = remaining(
                originalVirtualAmount, refundedVirtualAmount
        );
        if (requestedAmount.compareTo(remainingWechat.add(remainingVirtual)) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "退款金额超过原支付构成可退金额");
        }
        BigDecimal wechatRefund = requestedAmount.min(remainingWechat);
        BigDecimal virtualRefund = requestedAmount.subtract(wechatRefund);
        if (virtualRefund.compareTo(remainingVirtual) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "虚拟币退款超过剩余可退金额");
        }
        return new RefundAllocation(
                requestedAmount,
                wechatRefund,
                virtualRefund
        );
    }

    private BigDecimal remaining(BigDecimal original, BigDecimal refunded) {
        BigDecimal originalValue = original == null ? BigDecimal.ZERO : original;
        BigDecimal refundedValue = refunded == null ? BigDecimal.ZERO : refunded;
        if (originalValue.signum() < 0 || refundedValue.signum() < 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "原支付或已退款金额不合法");
        }
        return originalValue.subtract(refundedValue).max(BigDecimal.ZERO);
    }

    public record RefundAllocation(
            BigDecimal totalAmount,
            BigDecimal wechatAmount,
            BigDecimal virtualCurrencyAmount
    ) {
    }
}
