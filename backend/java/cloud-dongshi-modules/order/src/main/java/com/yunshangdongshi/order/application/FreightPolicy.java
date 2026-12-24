package com.yunshangdongshi.order.application;

import java.math.BigDecimal;

public interface FreightPolicy {
    BigDecimal calculate(long villageId, BigDecimal goodsAmount);
}
