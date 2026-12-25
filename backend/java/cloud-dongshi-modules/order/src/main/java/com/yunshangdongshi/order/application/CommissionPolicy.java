package com.yunshangdongshi.order.application;

import java.math.BigDecimal;

public interface CommissionPolicy {
    CommissionSnapshot resolve(long villageId);

    record CommissionSnapshot(long ruleVersionId, BigDecimal rate) {
    }
}
