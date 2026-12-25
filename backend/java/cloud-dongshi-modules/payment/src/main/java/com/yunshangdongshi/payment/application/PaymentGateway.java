package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.payment.domain.PaymentMerchantRecord;

import java.math.BigDecimal;
import java.util.Map;

public interface PaymentGateway {
    CreatedPayment create(String orderNo, BigDecimal amount);
    default CreatedPayment create(CreateCommand command) {
        return create(command.orderNo(), command.amount());
    }
    VerifiedPayment verifyCallback(String payload, String signature);
    RefundResult refund(String refundNo, BigDecimal amount);
    QueryResult query(String orderNo, String channelTransactionNo);
    CloseResult close(String orderNo, String channelTransactionNo);

    record CreateCommand(
            String orderNo,
            String paymentPlanNo,
            int componentNo,
            String channel,
            BigDecimal amount,
            PaymentMerchantRecord merchant
    ) {
    }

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
