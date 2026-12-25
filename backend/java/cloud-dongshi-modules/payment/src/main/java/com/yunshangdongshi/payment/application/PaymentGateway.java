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
    default RefundResult refund(RefundCommand command) {
        return refund(command.refundNo(), command.amount());
    }
    RefundCallback verifyRefundCallback(String payload, String signature);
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
    record RefundCommand(
            String refundNo,
            String orderNo,
            String paymentPlanNo,
            String merchantConfigNo,
            BigDecimal amount
    ) {
    }

    record RefundResult(String channelRefundNo, RefundState state, String message) {
        public boolean success() {
            return state == RefundState.SUCCESS;
        }
    }

    record RefundCallback(
            String refundNo,
            String channelRefundNo,
            BigDecimal amount,
            RefundState state
    ) {
    }
    record QueryResult(PaymentState state, BigDecimal amount, String message) {}
    record CloseResult(boolean success, String message) {}

    enum PaymentState {
        SUCCESS,
        PENDING,
        CLOSED,
        UNKNOWN
    }

    enum RefundState {
        SUCCESS,
        PROCESSING,
        FAILED,
        UNKNOWN
    }
}
