package com.yunshangdongshi.payment.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface PaymentChannelStatementAdapter {
    String channel();

    String sourceType();

    ChannelStatement fetch(
            LocalDate businessDate,
            String merchantConfigNo
    );

    record ChannelStatement(
            List<ChannelPaymentRecord> payments,
            List<ChannelRefundRecord> refunds
    ) {
    }

    record ChannelPaymentRecord(
            String channelTransactionNo,
            String orderNo,
            String merchantConfigNo,
            BigDecimal amount,
            String status,
            Instant occurredAt
    ) {
    }

    record ChannelRefundRecord(
            String channelRefundNo,
            String refundNo,
            String merchantConfigNo,
            BigDecimal amount,
            String status,
            Instant occurredAt
    ) {
    }
}
