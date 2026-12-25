package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.payment.domain.PaymentPlanRecord;
import com.yunshangdongshi.payment.persistence.PaymentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {
    private final PaymentMapper mapper;
    private final OrderService orderService;
    private final PaymentGateway gateway;

    public PaymentService(PaymentMapper mapper, OrderService orderService, PaymentGateway gateway) {
        this.mapper = mapper;
        this.orderService = orderService;
        this.gateway = gateway;
    }

    @Transactional
    public Map<String, String> createPayment(long userId, String orderNo, String idempotencyKey) {
        PaymentPlanRecord existingPlan = mapper.selectPlanByIdempotency(userId, idempotencyKey);
        if (existingPlan != null) {
            if (!existingPlan.orderNo().equals(orderNo)) {
                throw new BusinessException(ErrorCode.CONFLICT, "幂等键已用于其他订单");
            }
            String existingChannelNo = mapper.selectChannelTransactionNo(existingPlan.paymentPlanNo());
            return Map.of(
                    "paymentPlanNo", existingPlan.paymentPlanNo(),
                    "channelTransactionNo", existingChannelNo == null ? "" : existingChannelNo,
                    "amount", existingPlan.amount().toPlainString(),
                    "status", existingPlan.status()
            );
        }
        OrderRecord order = orderService.get(orderNo);
        if (order.getUserId() != userId || !"UNPAID".equals(order.getPaymentStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单不可支付");
        }
        String planNo = "PAY-" + UUID.randomUUID();
        mapper.insertPlan(planNo, orderNo, userId, order.getVillageId(),
                order.getPayAmount(), "WECHAT_SANDBOX", idempotencyKey);
        var created = gateway.create(orderNo, order.getPayAmount());
        mapper.insertTransaction("TXN-" + UUID.randomUUID(), planNo,
                created.channelTransactionNo(), order.getPayAmount());
        return Map.of(
                "paymentPlanNo", planNo,
                "channelTransactionNo", created.channelTransactionNo(),
                "amount", order.getPayAmount().toPlainString(),
                "status", "PENDING"
        );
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
        if (plan.amount().compareTo(verified.amount()) != 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "支付金额不一致");
        }
        if (mapper.markPlanPaid(plan.paymentPlanNo()) == 1) {
            if (!orderService.markPaid(plan.orderNo(), verified.amount())) {
                mapper.insertException(
                        "PEX-" + UUID.randomUUID(),
                        plan.orderNo(),
                        plan.paymentPlanNo(),
                        verified.channelTransactionNo(),
                        "LATE_PAYMENT_SUCCESS",
                        "支付成功时订单已取消，需人工核对退款"
                );
            }
            return;
        }
        PaymentPlanRecord current = mapper.selectPlan(plan.paymentPlanNo());
        if (current != null && "PAID".equals(current.status())) {
            orderService.markPaid(plan.orderNo(), verified.amount());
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

    @Transactional
    public void refund(String orderNo, BigDecimal amount, String idempotencyKey) {
        PaymentMapper.RefundRecord existing = mapper.selectRefundByIdempotency(idempotencyKey);
        if (existing != null) {
            if (!orderNo.equals(existing.getOrderNo()) || existing.getAmount().compareTo(amount) != 0) {
                throw new BusinessException(ErrorCode.CONFLICT, "幂等键已用于其他退款请求");
            }
            return;
        }
        OrderRecord order = orderService.get(orderNo);
        BigDecimal refunded = mapper.totalRefunded(orderNo);
        if (amount == null || amount.signum() <= 0
                || refunded.add(amount).compareTo(order.getPaidAmount()) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "退款金额超过可退金额");
        }
        PaymentPlanRecord plan = mapper.selectLatestPlan(orderNo);
        var result = gateway.refund("RFD-" + UUID.randomUUID(), amount);
        if (!result.success()) {
            throw new BusinessException(ErrorCode.CONFLICT, "退款渠道处理失败");
        }
        mapper.insertRefund("RFD-" + UUID.randomUUID(), orderNo, plan.paymentPlanNo(), amount, idempotencyKey);
        orderService.addRefundedAmount(orderNo, amount);
    }

    public boolean matchesProcessedRefund(String orderNo, BigDecimal amount, String idempotencyKey) {
        PaymentMapper.RefundRecord existing = mapper.selectRefundByIdempotency(idempotencyKey);
        return existing != null
                && orderNo.equals(existing.getOrderNo())
                && existing.getAmount().compareTo(amount) == 0
                && "SUCCESS".equals(existing.getStatus());
    }
}
