package com.yunshangdongshi.payment.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "sandbox")
public class SandboxPaymentGateway implements PaymentGateway {
    private final Map<String, SandboxState> states = new ConcurrentHashMap<>();
    private final Map<String, SandboxRefundState> refundStates = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> queryCounts =
            new ConcurrentHashMap<>();

    public void reset() {
        states.clear();
        refundStates.clear();
        queryCounts.clear();
    }

    @Override
    public CreatedPayment create(String orderNo, BigDecimal amount) {
        String channelNo = "SBX-" + UUID.randomUUID();
        states.put(
                channelNo,
                new SandboxState(
                        orderNo,
                        null,
                        PaymentState.PENDING,
                        amount,
                        Instant.now(),
                        null
                )
        );
        return new CreatedPayment(channelNo, Map.of(
                "channel", "WECHAT_SANDBOX",
                "channelTransactionNo", channelNo,
                "amount", amount.toPlainString()
        ));
    }

    @Override
    public CreatedPayment create(CreateCommand command) {
        String channelNo = "SBX-" + UUID.randomUUID();
        states.put(
                channelNo,
                new SandboxState(
                        command.orderNo(),
                        command.merchant() == null
                                ? null : command.merchant().merchantConfigNo(),
                        PaymentState.PENDING,
                        command.amount(),
                        Instant.now(),
                        null
                )
        );
        return new CreatedPayment(channelNo, Map.of(
                "channel", "WECHAT_SANDBOX",
                "channelTransactionNo", channelNo,
                "amount", command.amount().toPlainString(),
                "merchantConfigNo", command.merchant().merchantConfigNo(),
                "subMerchantId", command.merchant().subMerchantId()
        ));
    }

    @Override
    public VerifiedPayment verifyCallback(String payload, String signature) {
        if (!"sandbox-valid".equals(signature)) {
            throw new IllegalArgumentException("invalid signature");
        }
        String[] values = payload.split("\\|");
        if (values.length < 3) {
            throw new IllegalArgumentException("invalid payload");
        }
        String channelNo = values[0];
        BigDecimal amount = new BigDecimal(values[1]);
        boolean success = "SUCCESS".equals(values[2]);
        states.computeIfPresent(channelNo, (key, state) -> {
            if (success && state.amount().compareTo(amount) == 0) {
                return new SandboxState(
                        state.orderNo(),
                        state.merchantConfigNo(),
                        PaymentState.SUCCESS,
                        state.amount(),
                        state.createdAt(),
                        Instant.now()
                );
            }
            return state;
        });
        return new VerifiedPayment(channelNo, amount, success);
    }

    @Override
    public RefundResult refund(String refundNo, BigDecimal amount) {
        String channelRefundNo = "SBX-RFD-" + UUID.randomUUID();
        Instant now = Instant.now();
        refundStates.put(
                refundNo,
                new SandboxRefundState(
                        refundNo,
                        channelRefundNo,
                        null,
                        amount,
                        RefundState.SUCCESS,
                        now,
                        now
                )
        );
        return new RefundResult(
                channelRefundNo,
                RefundState.SUCCESS,
                "沙箱退款成功"
        );
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        String channelRefundNo = "SBX-RFD-" + UUID.randomUUID();
        Instant now = Instant.now();
        refundStates.put(
                command.refundNo(),
                new SandboxRefundState(
                        command.refundNo(),
                        channelRefundNo,
                        command.merchantConfigNo(),
                        command.amount(),
                        RefundState.SUCCESS,
                        now,
                        now
                )
        );
        return new RefundResult(channelRefundNo, RefundState.SUCCESS, "沙箱退款成功");
    }

    @Override
    public RefundCallback verifyRefundCallback(String payload, String signature) {
        if (!"sandbox-valid".equals(signature)) {
            throw new IllegalArgumentException("invalid signature");
        }
        String[] values = payload.split("\\|");
        if (values.length < 4) {
            throw new IllegalArgumentException("invalid refund callback payload");
        }
        RefundState state = RefundState.valueOf(values[3]);
        BigDecimal amount = new BigDecimal(values[2]);
        refundStates.computeIfPresent(values[0], (key, current) -> {
            if (current.amount().compareTo(amount) == 0) {
                return new SandboxRefundState(
                        current.refundNo(),
                        values[1],
                        current.merchantConfigNo(),
                        current.amount(),
                        state,
                        current.createdAt(),
                        Instant.now()
                );
            }
            return current;
        });
        return new RefundCallback(values[0], values[1], amount, state);
    }

    @Override
    public QueryResult query(String orderNo, String channelTransactionNo) {
        queryCounts.computeIfAbsent(
                channelTransactionNo,
                ignored -> new AtomicInteger()
        ).incrementAndGet();
        SandboxState state = states.get(channelTransactionNo);
        if (state == null) {
            return new QueryResult(PaymentState.UNKNOWN, null, "沙箱渠道无此交易状态");
        }
        return new QueryResult(
                state.state(),
                state.amount(),
                "沙箱渠道状态: " + state.state()
        );
    }

    public int queryCount(String channelTransactionNo) {
        AtomicInteger count = queryCounts.get(channelTransactionNo);
        return count == null ? 0 : count.get();
    }

    @Override
    public CloseResult close(String orderNo, String channelTransactionNo) {
        SandboxState current = states.get(channelTransactionNo);
        if (current == null) {
            return new CloseResult(false, "沙箱渠道无此交易");
        }
        if (current.state() == PaymentState.SUCCESS) {
            return new CloseResult(false, "交易已成功，不能关单");
        }
        states.put(
                channelTransactionNo,
                new SandboxState(
                        current.orderNo(),
                        current.merchantConfigNo(),
                        PaymentState.CLOSED,
                        current.amount(),
                        current.createdAt(),
                        current.paidAt()
                )
        );
        return new CloseResult(true, "沙箱交易已关闭");
    }

    List<SandboxPaymentSnapshot> paymentSnapshots() {
        return states.entrySet().stream()
                .map(entry -> new SandboxPaymentSnapshot(
                        entry.getKey(),
                        entry.getValue().orderNo(),
                        entry.getValue().merchantConfigNo(),
                        entry.getValue().amount(),
                        entry.getValue().state(),
                        entry.getValue().createdAt(),
                        entry.getValue().paidAt()
                ))
                .toList();
    }

    List<SandboxRefundSnapshot> refundSnapshots() {
        return refundStates.values().stream()
                .map(state -> new SandboxRefundSnapshot(
                        state.refundNo(),
                        state.channelRefundNo(),
                        state.merchantConfigNo(),
                        state.amount(),
                        state.state(),
                        state.createdAt(),
                        state.resultAt()
                ))
                .toList();
    }

    private record SandboxState(
            String orderNo,
            String merchantConfigNo,
            PaymentState state,
            BigDecimal amount,
            Instant createdAt,
            Instant paidAt
    ) {
    }

    private record SandboxRefundState(
            String refundNo,
            String channelRefundNo,
            String merchantConfigNo,
            BigDecimal amount,
            RefundState state,
            Instant createdAt,
            Instant resultAt
    ) {
    }

    record SandboxPaymentSnapshot(
            String channelTransactionNo,
            String orderNo,
            String merchantConfigNo,
            BigDecimal amount,
            PaymentState state,
            Instant createdAt,
            Instant paidAt
    ) {
    }

    record SandboxRefundSnapshot(
            String refundNo,
            String channelRefundNo,
            String merchantConfigNo,
            BigDecimal amount,
            RefundState state,
            Instant createdAt,
            Instant resultAt
    ) {
    }
}
