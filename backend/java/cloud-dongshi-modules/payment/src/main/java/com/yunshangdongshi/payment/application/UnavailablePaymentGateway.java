package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "unavailable", matchIfMissing = true)
public class UnavailablePaymentGateway implements PaymentGateway {
    @Override
    public CreatedPayment create(String orderNo, BigDecimal amount) {
        throw unavailable();
    }

    @Override
    public VerifiedPayment verifyCallback(String payload, String signature) {
        throw unavailable();
    }

    @Override
    public RefundResult refund(String refundNo, BigDecimal amount) {
        throw unavailable();
    }

    @Override
    public RefundCallback verifyRefundCallback(String payload, String signature) {
        throw unavailable();
    }

    @Override
    public QueryResult query(String orderNo, String channelTransactionNo) {
        throw unavailable();
    }

    @Override
    public CloseResult close(String orderNo, String channelTransactionNo) {
        throw unavailable();
    }

    private BusinessException unavailable() {
        return new BusinessException(ErrorCode.CONFLICT, "支付渠道尚未配置");
    }
}
