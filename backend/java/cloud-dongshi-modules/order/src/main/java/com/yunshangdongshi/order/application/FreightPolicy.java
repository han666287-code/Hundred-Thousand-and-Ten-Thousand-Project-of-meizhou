package com.yunshangdongshi.order.application;

import com.yunshangdongshi.order.domain.DeliveryRegion;
import com.yunshangdongshi.order.domain.FreightQuote;

import java.math.BigDecimal;

public interface FreightPolicy {
    FreightQuote quote(long villageId, BigDecimal goodsAmount, DeliveryRegion deliveryRegion);
}
