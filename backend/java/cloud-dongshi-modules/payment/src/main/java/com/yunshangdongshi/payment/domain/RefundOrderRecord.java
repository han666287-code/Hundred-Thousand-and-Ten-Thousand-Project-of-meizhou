package com.yunshangdongshi.payment.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RefundOrderRecord(
        Long id,
        String refundNo,
        String orderNo,
        String paymentPlanNo,
        String aftersaleNo,
        BigDecimal amount,
        BigDecimal wechatRefundAmount,
        BigDecimal virtualCurrencyRefundAmount,
        String merchantConfigNo,
        Integer compositionVersion,
        String status,
        String channelRefundNo,
        String failureReason,
        String idempotencyKey,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
