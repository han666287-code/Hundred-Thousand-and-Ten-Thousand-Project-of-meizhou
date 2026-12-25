package com.yunshangdongshi.order.application;

import java.math.BigDecimal;

public interface OrderRefundPort {
    void refundFullOrder(String orderNo, BigDecimal amount, String idempotencyKey);
}
