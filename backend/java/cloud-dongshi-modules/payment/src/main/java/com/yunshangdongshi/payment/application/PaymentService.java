package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.order.application.CommissionEventPort;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.payment.domain.PaymentMerchantRecord;
import com.yunshangdongshi.payment.domain.PaymentPlanRecord;
import com.yunshangdongshi.payment.persistence.PaymentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {
    private final PaymentMapper mapper;
    private final OrderService orderService;
    private final PaymentGateway gateway;
    private final PaymentMerchantService merchantService;
    private final PaymentCompositionService compositionService;
    private final PaymentRefundService refundService;
    private final CommissionEventPort commissionEventPort;

    public PaymentService(
            PaymentMapper mapper,
            OrderService orderService,
            PaymentGateway gateway,
            PaymentMerchantService merchantService,
            PaymentCompositionService compositionService,
            PaymentRefundService refundService,
            CommissionEventPort commissionEventPort
    ) {
        this.mapper = mapper;
        this.orderService = orderService;
        this.gateway = gateway;
        this.merchantService = merchantService;
        this.compositionService = compositionService;
        this.refundService = refundService;
        this.commissionEventPort = commissionEventPort;
    }

    @Transactional
    public Map<String, String> createPayment(long userId, String orderNo, String idempotencyKey) {
        PaymentPlanRecord existingPlan = mapper.selectPlanByIdempotency(userId, idempotencyKey);
        if (existingPlan != null) {
            if (!existingPlan.orderNo().equals(orderNo)) {
                throw new BusinessException(ErrorCode.CONFLICT, "幂等键已用于其他订单");
            }
            String existingChannelNo = mapper.selectChannelTransactionNo(existingPlan.paymentPlanNo());
            return response(existingPlan, existingChannelNo);
        }
        OrderRecord order = orderService.get(orderNo);
        if (order.getUserId() != userId || !"UNPAID".equals(order.getPaymentStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单不可支付");
        }
        PaymentMerchantRecord merchant = merchantService.resolveForOrder(order.getVillageId());
        PaymentCompositionService.Composition composition =
                compositionService.compose(order.getPayAmount());
        PaymentCompositionService.PlannedComponent wechatComponent =
                composition.components().stream()
                        .filter(component -> "WECHAT".equals(component.channelType()))
                        .findFirst()
                        .orElseThrow(() -> new BusinessException(
                                ErrorCode.CONFLICT, "支付构成缺少微信支付组件"
                        ));
        String planNo = "PAY-" + UUID.randomUUID();
        mapper.insertPlan(planNo, orderNo, userId, order.getVillageId(),
                order.getPayAmount(),
                "SANDBOX".equals(merchant.status()) ? "WECHAT_SANDBOX" : "WECHAT",
                idempotencyKey,
                merchant.id(),
                merchant.merchantConfigNo(),
                merchant.version(),
                composition.version(),
                composition.wechatAmount(),
                composition.virtualCurrencyAmount());
        for (PaymentCompositionService.PlannedComponent component : composition.components()) {
            boolean wechat = "WECHAT".equals(component.channelType());
            mapper.insertComponent(
                    planNo,
                    component.componentNo(),
                    component.channelType(),
                    component.amount(),
                    null,
                    wechat ? merchant.id() : null,
                    wechat ? merchant.merchantConfigNo() : null
            );
        }
        var created = gateway.create(new PaymentGateway.CreateCommand(
                orderNo,
                planNo,
                wechatComponent.componentNo(),
                "WECHAT",
                wechatComponent.amount(),
                merchant
        ));
        mapper.insertTransaction("TXN-" + UUID.randomUUID(), planNo,
                wechatComponent.componentNo(), "WECHAT", merchant.merchantConfigNo(),
                created.channelTransactionNo(), wechatComponent.amount());
        return response(mapper.selectPlan(planNo), created.channelTransactionNo());
    }

    @Transactional
    public void callback(String payload, String signature) {
        PaymentGateway.VerifiedPayment verified;
        try {
            verified = gateway.verifyCallback(payload, signature);
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "支付回调验签失败");
        }
        if (!verified.success()) {
            return;
        }
        if (mapper.markTransactionSuccess(verified.channelTransactionNo(), payload) == 0) {
            return;
        }
        PaymentPlanRecord plan = mapper.selectPlan(
                mapper.selectPlanByChannel(verified.channelTransactionNo())
        );
        BigDecimal expectedAmount = mapper.selectComponentAmount(
                plan.paymentPlanNo(), "WECHAT"
        );
        if (expectedAmount == null) {
            expectedAmount = plan.amount();
        }
        if (expectedAmount.compareTo(verified.amount()) != 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "支付金额不一致");
        }
        mapper.markComponentSuccess(
                plan.paymentPlanNo(),
                "WECHAT",
                verified.channelTransactionNo(),
                "WECHAT 渠道支付成功"
        );
        if (mapper.countPendingComponents(plan.paymentPlanNo()) > 0) {
            return;
        }
        if (mapper.markPlanPaid(plan.paymentPlanNo()) == 1) {
            if (!orderService.markPaid(plan.orderNo(), plan.amount())) {
                mapper.insertException(
                        "PEX-" + UUID.randomUUID(),
                        plan.orderNo(),
                        plan.paymentPlanNo(),
                        verified.channelTransactionNo(),
                        "LATE_PAYMENT_SUCCESS",
                        "支付成功时订单已取消，需人工核对退款"
                );
            } else {
                commissionEventPort.accruePaidOrder(
                        plan.orderNo(),
                        plan.wechatAmount(),
                        plan.virtualCurrencyAmount()
                );
            }
            return;
        }
        PaymentPlanRecord current = mapper.selectPlan(plan.paymentPlanNo());
        if (current != null && "PAID".equals(current.status())) {
            if (orderService.markPaid(plan.orderNo(), plan.amount())) {
                commissionEventPort.accruePaidOrder(
                        plan.orderNo(),
                        plan.wechatAmount(),
                        plan.virtualCurrencyAmount()
                );
            }
            return;
        }
        String currentStatus = current == null ? "UNKNOWN" : current.status();
        mapper.insertException(
                "PEX-" + UUID.randomUUID(),
                plan.orderNo(),
                plan.paymentPlanNo(),
                verified.channelTransactionNo(),
                "LATE_PAYMENT_SUCCESS",
                "支付计划状态为 " + currentStatus + "，渠道回调成功，需人工核对"
        );
    }

    public void refund(String orderNo, BigDecimal amount, String idempotencyKey) {
        refundService.refund(orderNo, null, amount, idempotencyKey);
    }

    public void refund(
            String orderNo,
            String aftersaleNo,
            BigDecimal amount,
            String idempotencyKey
    ) {
        refundService.refund(orderNo, aftersaleNo, amount, idempotencyKey);
    }

    public boolean matchesProcessedRefund(String orderNo, BigDecimal amount, String idempotencyKey) {
        return refundService.matchesProcessedRefund(orderNo, amount, idempotencyKey);
    }

    private Map<String, String> response(PaymentPlanRecord plan, String channelNo) {
        Map<String, String> result = new LinkedHashMap<>();
        result.put("paymentPlanNo", plan.paymentPlanNo());
        result.put("channelTransactionNo", channelNo == null ? "" : channelNo);
        result.put("amount", plan.amount().toPlainString());
        result.put("status", plan.status());
        result.put("wechatAmount", plan.wechatAmount().toPlainString());
        result.put("virtualCurrencyAmount", plan.virtualCurrencyAmount().toPlainString());
        result.put("merchantConfigNo", plan.merchantConfigNo() == null
                ? "" : plan.merchantConfigNo());
        result.put("compositionVersion", String.valueOf(plan.compositionVersion()));
        return result;
    }
}
