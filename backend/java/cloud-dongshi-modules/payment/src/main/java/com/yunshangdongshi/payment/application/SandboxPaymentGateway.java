package com.yunshangdongshi.payment.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "sandbox")
public class SandboxPaymentGateway implements PaymentGateway {
    private final Map<String, SandboxState> states = new ConcurrentHashMap<>();
    private final Map<String, SandboxRefundState> refundStates = new ConcurrentHashMap<>();

    @Override
    public CreatedPayment create(String orderNo, BigDecimal amount) {
        String channelNo = "SBX-" + UUID.randomUUID();
        states.put(channelNo, new SandboxState(PaymentState.PENDING, amount));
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
                new SandboxState(PaymentState.PENDING, command.amount())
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
                return new SandboxState(PaymentState.SUCCESS, state.amount());
            }
            return state;
        });
        return new VerifiedPayment(channelNo, amount, success);
    }

    @Override
    public RefundResult refund(String refundNo, BigDecimal amount) {
        return new RefundResult(
                "SBX-RFD-" + UUID.randomUUID(),
                RefundState.SUCCESS,
                "沙箱退款成功"
        );
    }

    @Override
    public RefundResult refund(RefundCommand command) {
        String channelRefundNo = "SBX-RFD-" + UUID.randomUUID();
        refundStates.put(
                command.refundNo(),
                new SandboxRefundState(channelRefundNo, command.amount(), RefundState.SUCCESS)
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
        return new RefundCallback(values[0], values[1], amount, state);
    }

    @Override
    public QueryResult query(String orderNo, String channelTransactionNo) {
        SandboxState state = states.get(channelTransactionNo);
        if (state == null) {
            return new QueryResult(PaymentState.UNKNOWN, null, "沙箱渠道无此交易状态");
        }
        return new QueryResult(state.state(), state.amount(), "沙箱渠道状态: " + state.state());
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
        states.put(channelTransactionNo, new SandboxState(PaymentState.CLOSED, current.amount()));
        return new CloseResult(true, "沙箱交易已关闭");
    }

    private record SandboxState(PaymentState state, BigDecimal amount) {
    }

    private record SandboxRefundState(
            String channelRefundNo,
            BigDecimal amount,
            RefundState state
    ) {
    }
}
