package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.payment.domain.PaymentPlatformReconciliationFact;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

@Component
public class PaymentReconciliationDigestService {
    public String sourceDigest(
            PaymentChannelStatementAdapter.ChannelStatement statement
    ) {
        List<String> lines = new ArrayList<>();
        for (var record : statement.payments()) {
            lines.add("PAYMENT|" + nullToEmpty(record.channelTransactionNo())
                    + "|" + nullToEmpty(record.orderNo())
                    + "|" + nullToEmpty(record.merchantConfigNo())
                    + "|" + amount(record.amount())
                    + "|" + nullToEmpty(record.status()));
        }
        for (var record : statement.refunds()) {
            lines.add("REFUND|" + nullToEmpty(record.channelRefundNo())
                    + "|" + nullToEmpty(record.refundNo())
                    + "|" + nullToEmpty(record.merchantConfigNo())
                    + "|" + amount(record.amount())
                    + "|" + nullToEmpty(record.status()));
        }
        lines.sort(Comparator.naturalOrder());
        return sha256(String.join("\n", lines));
    }

    public String platformDigest(
            List<PaymentPlatformReconciliationFact> payments,
            List<PaymentPlatformReconciliationFact> refunds
    ) {
        List<String> lines = new ArrayList<>();
        for (var record : payments) {
            lines.add("PAYMENT|" + nullToEmpty(record.platformRecordNo())
                    + "|" + nullToEmpty(record.channelRecordNo())
                    + "|" + nullToEmpty(record.businessNo())
                    + "|" + amount(record.amount())
                    + "|" + nullToEmpty(record.status()));
        }
        for (var record : refunds) {
            lines.add("REFUND|" + nullToEmpty(record.platformRecordNo())
                    + "|" + nullToEmpty(record.channelRecordNo())
                    + "|" + nullToEmpty(record.businessNo())
                    + "|" + amount(record.amount())
                    + "|" + nullToEmpty(record.status()));
        }
        lines.sort(Comparator.naturalOrder());
        return sha256(String.join("\n", lines));
    }

    public String runKey(
            LocalDate businessDate,
            String channel,
            String merchantConfigNo,
            String sourceDigest,
            String platformDigest
    ) {
        return sha256(
                "DAILY|" + businessDate
                        + "|" + channel
                        + "|" + nullToEmpty(merchantConfigNo)
                        + "|" + sourceDigest
                        + "|" + platformDigest
        );
    }

    public String itemKey(
            PaymentReconciliationComparator.ItemDraft draft
    ) {
        return sha256(
                draft.reconciliationType()
                        + "|" + draft.businessNo()
                        + "|" + nullToEmpty(draft.channelRecordNo())
                        + "|" + nullToEmpty(draft.platformRecordNo())
                        + "|" + draft.differenceType()
        );
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(value.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String amount(BigDecimal value) {
        return value == null ? ""
                : value.stripTrailingZeros().toPlainString();
    }
}
