package com.yunshangdongshi.payment.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "sandbox")
public class SandboxChannelStatementAdapter
        implements PaymentChannelStatementAdapter {
    private final SandboxPaymentGateway gateway;

    public SandboxChannelStatementAdapter(SandboxPaymentGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public String channel() {
        return "WECHAT_SANDBOX";
    }

    @Override
    public String sourceType() {
        return "SANDBOX";
    }

    @Override
    public ChannelStatement fetch(
            LocalDate businessDate,
            String merchantConfigNo
    ) {
        List<ChannelPaymentRecord> payments = gateway.paymentSnapshots()
                .stream()
                .filter(record -> matches(
                        businessDate,
                        merchantConfigNo,
                        record.createdAt(),
                        record.merchantConfigNo()
                ))
                .map(record -> new ChannelPaymentRecord(
                        record.channelTransactionNo(),
                        record.orderNo(),
                        record.merchantConfigNo(),
                        record.amount(),
                        record.state().name(),
                        record.paidAt() == null
                                ? record.createdAt() : record.paidAt()
                ))
                .toList();
        List<ChannelRefundRecord> refunds = gateway.refundSnapshots()
                .stream()
                .filter(record -> matches(
                        businessDate,
                        merchantConfigNo,
                        record.createdAt(),
                        record.merchantConfigNo()
                ))
                .map(record -> new ChannelRefundRecord(
                        record.channelRefundNo(),
                        record.refundNo(),
                        record.merchantConfigNo(),
                        record.amount(),
                        record.state().name(),
                        record.resultAt() == null
                                ? record.createdAt() : record.resultAt()
                ))
                .toList();
        return new ChannelStatement(payments, refunds);
    }

    private boolean matches(
            LocalDate businessDate,
            String merchantConfigNo,
            java.time.Instant occurredAt,
            String recordMerchantConfigNo
    ) {
        LocalDate recordDate = occurredAt.atZone(ZoneOffset.UTC).toLocalDate();
        if (!businessDate.equals(recordDate)) {
            return false;
        }
        return merchantConfigNo == null
                || merchantConfigNo.equals(recordMerchantConfigNo);
    }
}
