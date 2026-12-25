package com.yunshangdongshi.order.application;

import java.math.BigDecimal;

public interface CommissionEventPort {
    void accruePaidOrder(
            String orderNo,
            BigDecimal planWechatAmount,
            BigDecimal planVirtualCurrencyAmount
    );

    void recordRefundAdjustment(
            String orderNo,
            String refundNo,
            BigDecimal refundAmount
    );
}
