package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.order.application.OrderRefundPort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class PaymentOrderRefundAdapter implements OrderRefundPort {
    private final PaymentService paymentService;

    public PaymentOrderRefundAdapter(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Override
    public void refundFullOrder(String orderNo, BigDecimal amount, String idempotencyKey) {
        paymentService.refund(orderNo, amount, idempotencyKey);
    }
}
