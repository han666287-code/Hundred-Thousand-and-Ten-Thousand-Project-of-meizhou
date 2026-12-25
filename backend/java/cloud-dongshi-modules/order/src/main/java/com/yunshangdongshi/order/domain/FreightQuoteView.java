package com.yunshangdongshi.order.domain;

import java.math.BigDecimal;

public record FreightQuoteView(
        long villageId,
        Long addressId,
        String deliveryMode,
        BigDecimal goodsAmount,
        BigDecimal freightAmount,
        BigDecimal orderAmount,
        FreightQuoteStatus status,
        String ruleVersion,
        String reason
) {
}
