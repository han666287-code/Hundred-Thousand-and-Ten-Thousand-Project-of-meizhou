package com.yunshangdongshi.finance.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CommissionRuleVersionRecord(
        Long id,
        Long ruleId,
        int versionNo,
        BigDecimal rate,
        String status,
        LocalDateTime effectiveFrom,
        LocalDateTime effectiveTo,
        String reason,
        Long createdBy,
        Long activatedBy,
        LocalDateTime createdAt,
        LocalDateTime activatedAt
) {
}
