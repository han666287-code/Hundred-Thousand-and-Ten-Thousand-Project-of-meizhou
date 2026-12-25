package com.yunshangdongshi.order.domain;

import java.math.BigDecimal;

public record FreightQuote(
        FreightQuoteStatus status,
        BigDecimal freightAmount,
        String ruleVersion,
        String reason
) {
    public boolean chargeable() {
        return status == FreightQuoteStatus.CONFIGURED && freightAmount != null;
    }
}
