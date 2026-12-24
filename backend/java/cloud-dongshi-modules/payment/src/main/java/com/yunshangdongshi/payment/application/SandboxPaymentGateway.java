package com.yunshangdongshi.payment.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "sandbox")
public class SandboxPaymentGateway implements PaymentGateway {
    @Override
    public CreatedPayment create(String orderNo, BigDecimal amount) {
        String channelNo = "SBX-" + UUID.randomUUID();
        return new CreatedPayment(channelNo, Map.of(
                "channel", "WECHAT_SANDBOX",
                "channelTransactionNo", channelNo,
                "amount", amount.toPlainString()
        ));
    }

    @Override
    public VerifiedPayment verifyCallback(String payload, String signature) {
        if (!"sandbox-valid".equals(signature)) {
            throw new IllegalArgumentException("invalid signature");
        }
        String[] values = payload.split("\\|");
        return new VerifiedPayment(values[0], new BigDecimal(values[1]), "SUCCESS".equals(values[2]));
    }

    @Override
    public RefundResult refund(String refundNo, BigDecimal amount) {
        return new RefundResult("SBX-RFD-" + UUID.randomUUID(), true);
    }
}
