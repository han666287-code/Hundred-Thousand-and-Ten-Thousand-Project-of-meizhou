package com.yunshangdongshi.finance.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaidOrderWithoutCommissionAccrual(
        String orderNo,
        Long villageId,
        LocalDateTime paidAt,
        BigDecimal paidAmount
) {
}
