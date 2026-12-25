package com.yunshangdongshi.payment.domain;

import java.math.BigDecimal;

public record PaymentPlanRecord(
        Long id,
        String paymentPlanNo,
        String orderNo,
        Long userId,
        Long villageId,
        BigDecimal amount,
        String channel,
        String status,
        Long merchantConfigId,
        String merchantConfigNo,
        Integer merchantConfigVersion,
        int compositionVersion,
        BigDecimal wechatAmount,
        BigDecimal virtualCurrencyAmount
) {
}
