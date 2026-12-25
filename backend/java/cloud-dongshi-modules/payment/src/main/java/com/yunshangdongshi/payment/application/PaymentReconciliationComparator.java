package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.payment.domain.PaymentPlatformReconciliationFact;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class PaymentReconciliationComparator {
    public ComparisonResult compare(
            PaymentChannelStatementAdapter.ChannelStatement statement,
            List<PaymentPlatformReconciliationFact> platformPayments,
            List<PaymentPlatformReconciliationFact> platformRefunds
    ) {
        List<ItemDraft> items = new ArrayList<>(comparePayments(
                statement.payments(), platformPayments
        ));
        items.addAll(compareRefunds(
                statement.refunds(), platformRefunds
        ));
        int matchedPayments = matched(items, "PAYMENT");
        int matchedRefunds = matched(items, "REFUND");
        int discrepancies = (int) items.stream()
                .filter(draft -> !"MATCHED".equals(draft.differenceType()))
                .count();
        return new ComparisonResult(
                List.copyOf(items),
                matchedPayments,
                matchedRefunds,
                discrepancies
        );
    }

    private List<ItemDraft> comparePayments(
            List<PaymentChannelStatementAdapter.ChannelPaymentRecord> channel,
            List<PaymentPlatformReconciliationFact> platform
    ) {
        List<Fact> channelFacts = channel.stream()
                .map(record -> new Fact(
                        record.orderNo(),
                        record.channelTransactionNo(),
                        null,
                        record.amount(),
                        record.status()
                ))
                .toList();
        List<Fact> platformFacts = platform.stream()
                .map(record -> new Fact(
                        record.businessNo(),
                        record.channelRecordNo(),
                        record.platformRecordNo(),
                        record.amount(),
                        record.status()
                ))
                .toList();
        return compare("PAYMENT", channelFacts, platformFacts);
    }

    private List<ItemDraft> compareRefunds(
            List<PaymentChannelStatementAdapter.ChannelRefundRecord> channel,
            List<PaymentPlatformReconciliationFact> platform
    ) {
        List<Fact> channelFacts = channel.stream()
                .map(record -> new Fact(
                        record.refundNo(),
                        record.channelRefundNo(),
                        null,
                        record.amount(),
                        record.status()
                ))
                .toList();
        List<Fact> platformFacts = platform.stream()
                .map(record -> new Fact(
                        record.businessNo(),
                        record.channelRecordNo(),
                        record.platformRecordNo(),
                        record.amount(),
                        record.status()
                ))
                .toList();
        return compare("REFUND", channelFacts, platformFacts);
    }

    private List<ItemDraft> compare(
            String type,
            List<Fact> channel,
            List<Fact> platform
    ) {
        Map<String, Deque<Fact>> platformByChannelNo = new LinkedHashMap<>();
        for (Fact fact : platform) {
            if (hasText(fact.channelRecordNo())) {
                platformByChannelNo.computeIfAbsent(
                        fact.channelRecordNo(), key -> new ArrayDeque<>()
                ).addLast(fact);
            }
        }
        List<ItemDraft> drafts = new ArrayList<>();
        for (Fact channelFact : channel) {
            Fact platformFact = null;
            if (hasText(channelFact.channelRecordNo())) {
                Deque<Fact> candidates = platformByChannelNo.get(
                        channelFact.channelRecordNo()
                );
                if (candidates != null && !candidates.isEmpty()) {
                    platformFact = candidates.removeFirst();
                }
            }
            if (platformFact == null) {
                drafts.add(item(
                        type,
                        safeBusinessNo(
                                channelFact.businessNo(),
                                channelFact.channelRecordNo()
                        ),
                        channelFact.channelRecordNo(),
                        null,
                        channelFact.amount(),
                        null,
                        channelFact.status(),
                        null,
                        "CHANNEL_ONLY",
                        "渠道存在记录，平台不存在对应交易"
                ));
                continue;
            }
            String differenceType = differenceType(channelFact, platformFact);
            drafts.add(item(
                    type,
                    safeBusinessNo(
                            platformFact.businessNo(),
                            platformFact.channelRecordNo()
                    ),
                    channelFact.channelRecordNo(),
                    platformFact.platformRecordNo(),
                    channelFact.amount(),
                    platformFact.amount(),
                    channelFact.status(),
                    platformFact.status(),
                    differenceType,
                    differenceSummary(
                            differenceType, channelFact, platformFact
                    )
            ));
        }
        for (Deque<Fact> remaining : platformByChannelNo.values()) {
            for (Fact platformFact : remaining) {
                drafts.add(platformOnly(type, platformFact));
            }
        }
        for (Fact platformFact : platform) {
            if (!hasText(platformFact.channelRecordNo())) {
                drafts.add(platformOnly(type, platformFact));
            }
        }
        return drafts;
    }

    private ItemDraft platformOnly(String type, Fact platformFact) {
        return item(
                type,
                safeBusinessNo(
                        platformFact.businessNo(),
                        platformFact.platformRecordNo()
                ),
                platformFact.channelRecordNo(),
                platformFact.platformRecordNo(),
                null,
                platformFact.amount(),
                null,
                platformFact.status(),
                "PLATFORM_ONLY",
                "平台存在记录，渠道不存在对应交易"
        );
    }

    private String differenceType(Fact channel, Fact platform) {
        if (!equalText(channel.businessNo(), platform.businessNo())) {
            return "BUSINESS_NO_MISMATCH";
        }
        if (channel.amount() == null || platform.amount() == null
                || channel.amount().compareTo(platform.amount()) != 0) {
            return "AMOUNT_MISMATCH";
        }
        if (!equalText(channel.status(), platform.status())) {
            return "STATUS_MISMATCH";
        }
        return "MATCHED";
    }

    private String differenceSummary(
            String differenceType,
            Fact channel,
            Fact platform
    ) {
        if ("MATCHED".equals(differenceType)) {
            return "渠道与平台业务编号、金额和状态一致";
        }
        return "渠道金额=" + amount(channel.amount())
                + ";平台金额=" + amount(platform.amount())
                + ";渠道状态=" + nullToEmpty(channel.status())
                + ";平台状态=" + nullToEmpty(platform.status())
                + ";渠道业务号=" + nullToEmpty(channel.businessNo())
                + ";平台业务号=" + nullToEmpty(platform.businessNo());
    }

    private ItemDraft item(
            String type,
            String businessNo,
            String channelRecordNo,
            String platformRecordNo,
            BigDecimal channelAmount,
            BigDecimal platformAmount,
            String channelStatus,
            String platformStatus,
            String differenceType,
            String summary
    ) {
        return new ItemDraft(
                type,
                businessNo,
                channelRecordNo,
                platformRecordNo,
                channelAmount,
                platformAmount,
                channelStatus,
                platformStatus,
                differenceType,
                summary
        );
    }

    private int matched(List<ItemDraft> drafts, String type) {
        return (int) drafts.stream()
                .filter(draft -> draft.reconciliationType().equals(type))
                .filter(draft -> "MATCHED".equals(draft.differenceType()))
                .count();
    }

    private String safeBusinessNo(String businessNo, String fallback) {
        if (hasText(businessNo)) {
            return businessNo;
        }
        if (hasText(fallback)) {
            return fallback;
        }
        return "UNKNOWN";
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private boolean equalText(String left, String right) {
        return nullToEmpty(left).equalsIgnoreCase(nullToEmpty(right));
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String amount(BigDecimal value) {
        return value == null ? ""
                : value.stripTrailingZeros().toPlainString();
    }

    public record ComparisonResult(
            List<ItemDraft> items,
            int matchedPayments,
            int matchedRefunds,
            int discrepancies
    ) {
    }

    public record ItemDraft(
            String reconciliationType,
            String businessNo,
            String channelRecordNo,
            String platformRecordNo,
            BigDecimal channelAmount,
            BigDecimal platformAmount,
            String channelStatus,
            String platformStatus,
            String differenceType,
            String differenceSummary
    ) {
    }

    private record Fact(
            String businessNo,
            String channelRecordNo,
            String platformRecordNo,
            BigDecimal amount,
            String status
    ) {
    }
}
