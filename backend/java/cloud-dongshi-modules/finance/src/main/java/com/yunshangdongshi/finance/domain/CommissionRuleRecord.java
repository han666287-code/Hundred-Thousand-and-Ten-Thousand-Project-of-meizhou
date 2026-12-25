package com.yunshangdongshi.finance.domain;

import java.time.LocalDateTime;

public record CommissionRuleRecord(
        Long id,
        String ruleCode,
        String ruleName,
        String scopeType,
        Long scopeId,
        String status,
        Long createdBy,
        LocalDateTime createdAt
) {
}
