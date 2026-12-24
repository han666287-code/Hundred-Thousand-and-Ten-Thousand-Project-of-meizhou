package com.yunshangdongshi.payment.application;

import java.math.BigDecimal;
import java.util.Map;

public interface PaymentGateway {
    CreatedPayment create(String orderNo, BigDecimal amount);
    VerifiedPayment verifyCallback(String payload, String signature);
    RefundResult refund(String refundNo, BigDecimal amount);

    record CreatedPayment(String channelTransactionNo, Map<String, String> payParams) {}
    record VerifiedPayment(String channelTransactionNo, BigDecimal amount, boolean success) {}
    record RefundResult(String channelRefundNo, boolean success) {}
}
