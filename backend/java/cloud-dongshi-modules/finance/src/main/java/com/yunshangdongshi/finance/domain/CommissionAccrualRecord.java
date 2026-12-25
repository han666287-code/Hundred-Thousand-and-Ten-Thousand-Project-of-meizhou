package com.yunshangdongshi.finance.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CommissionAccrualRecord(
        Long id,
        String accrualNo,
        String orderNo,
        Long villageId,
        Long ruleVersionId,
        BigDecimal commissionRate,
        BigDecimal productWechatAmount,
        BigDecimal productVirtualAmount,
        BigDecimal commissionBase,
        BigDecimal accruedAmount,
        String status,
        String roundingStatus,
        String settlementStatus,
        LocalDateTime createdAt
) {
}
