package com.yunshangdongshi.payment.application;

import java.math.BigDecimal;
import java.util.Map;

public interface PaymentGateway {
    CreatedPayment create(String orderNo, BigDecimal amount);
    VerifiedPayment verifyCallback(String payload, String signature);
    RefundResult refund(String refundNo, BigDecimal amount);
    QueryResult query(String orderNo, String channelTransactionNo);
    CloseResult close(String orderNo, String channelTransactionNo);

    record CreatedPayment(String channelTransactionNo, Map<String, String> payParams) {}
    record VerifiedPayment(String channelTransactionNo, BigDecimal amount, boolean success) {}
    record RefundResult(String channelRefundNo, boolean success) {}
    record QueryResult(PaymentState state, BigDecimal amount, String message) {}
    record CloseResult(boolean success, String message) {}

    enum PaymentState {
        SUCCESS,
        PENDING,
        CLOSED,
        UNKNOWN
    }
}
