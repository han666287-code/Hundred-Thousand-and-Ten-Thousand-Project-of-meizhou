package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.application.CommissionEventPort;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.domain.PaymentPlanRecord;
import com.yunshangdongshi.payment.domain.RefundOrderRecord;
import com.yunshangdongshi.payment.domain.RefundTransactionRecord;
import com.yunshangdongshi.payment.persistence.PaymentMapper;
import com.yunshangdongshi.payment.persistence.PaymentRefundMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentRefundService {
    private final PaymentMapper paymentMapper;
    private final PaymentRefundMapper refundMapper;
    private final OrderService orderService;
    private final PermissionService permissionService;
    private final PaymentGateway gateway;
    private final RefundAllocationService allocationService;
    private final CommissionEventPort commissionEventPort;
    private final TransactionTemplate transactionTemplate;

    public PaymentRefundService(
            PaymentMapper paymentMapper,
            PaymentRefundMapper refundMapper,
            OrderService orderService,
            PermissionService permissionService,
            PaymentGateway gateway,
            RefundAllocationService allocationService,
            CommissionEventPort commissionEventPort,
            PlatformTransactionManager transactionManager
    ) {
        this.paymentMapper = paymentMapper;
        this.refundMapper = refundMapper;
        this.orderService = orderService;
        this.permissionService = permissionService;
        this.gateway = gateway;
        this.allocationService = allocationService;
        this.commissionEventPort = commissionEventPort;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public void refund(
            String orderNo,
            String aftersaleNo,
            BigDecimal amount,
            String idempotencyKey
    ) {
        String key = requiredText(idempotencyKey, "退款幂等键", 100);
        RefundOrderRecord existing = refundMapper.selectByIdempotency(key);
        if (existing != null) {
            existingResult(existing, orderNo, amount);
            return;
        }
        OrderRecord order = orderService.get(orderNo);
        if (order.getPaidAmount() == null || order.getPaidAmount().signum() <= 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单尚未支付，不能退款");
        }
        PaymentPlanRecord plan = paymentMapper.selectLatestPlan(orderNo);
        if (plan == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "原支付计划不存在");
        }
        RefundAllocationService.RefundAllocation allocation = allocationService.allocate(
                amount,
                plan.wechatAmount(),
                plan.virtualCurrencyAmount(),
                refundMapper.totalWechatRefunded(orderNo),
                refundMapper.totalVirtualRefunded(orderNo)
        );
        if (allocation.virtualCurrencyAmount().signum() > 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "教师虚拟币退款账务尚未接入，不能自动退回虚拟币"
            );
        }

        String refundNo = "RFD-" + UUID.randomUUID();
        String attemptNo = "RFT-" + UUID.randomUUID();
        try {
            transactionTemplate.executeWithoutResult(status -> {
                refundMapper.insertRefundOrder(
                        refundNo,
                        orderNo,
                        plan.paymentPlanNo(),
                        aftersaleNo,
                        allocation.totalAmount(),
                        allocation.wechatAmount(),
                        allocation.virtualCurrencyAmount(),
                        plan.merchantConfigNo(),
                        plan.compositionVersion(),
                        key
                );
                refundMapper.insertAttempt(
                        attemptNo,
                        refundNo,
                        plan.merchantConfigNo(),
                        allocation.wechatAmount()
                );
            });
        } catch (DuplicateKeyException exception) {
            RefundOrderRecord concurrent = refundMapper.selectByIdempotency(key);
            if (concurrent == null) {
                throw new BusinessException(ErrorCode.CONFLICT, "退款幂等状态异常");
            }
            existingResult(concurrent, orderNo, amount);
            return;
        }

        PaymentGateway.RefundResult result;
        try {
            result = gateway.refund(new PaymentGateway.RefundCommand(
                    refundNo,
                    orderNo,
                    plan.paymentPlanNo(),
                    plan.merchantConfigNo(),
                    allocation.wechatAmount()
            ));
        } catch (BusinessException exception) {
            applyChannelResult(
                    refundNo, attemptNo, null,
                    PaymentGateway.RefundState.FAILED, exception.getMessage()
            );
            throw exception;
        } catch (RuntimeException exception) {
            applyChannelResult(
                    refundNo, attemptNo, null,
                    PaymentGateway.RefundState.UNKNOWN, exception.getMessage()
            );
            throw new BusinessException(
                    ErrorCode.CONFLICT, "退款渠道结果未知，已登记异常待核实"
            );
        }
        if (result == null || result.state() == null) {
            applyChannelResult(
                    refundNo, attemptNo, null,
                    PaymentGateway.RefundState.UNKNOWN, "退款渠道未返回状态"
            );
            throw new BusinessException(
                    ErrorCode.CONFLICT, "退款渠道结果未知，已登记异常待核实"
            );
        }
        applyChannelResult(
                refundNo,
                attemptNo,
                result.channelRefundNo(),
                result.state(),
                result.message()
        );
        if (result.state() != PaymentGateway.RefundState.SUCCESS) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, nonSuccessMessage(result.state())
            );
        }
    }

    public RefundOrderRecord callback(String payload, String signature) {
        PaymentGateway.RefundCallback callback;
        try {
            callback = gateway.verifyRefundCallback(payload, signature);
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "退款回调验签失败");
        }
        RefundOrderRecord refund = refundMapper.selectByRefundNo(callback.refundNo());
        if (refund == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String digest = sha256(payload);
        String callbackNo = "RCB-" + digest.substring(0, 48);
        if (callback.amount() == null
                || callback.amount().compareTo(refund.wechatRefundAmount()) != 0) {
            refundMapper.insertCallback(
                    callbackNo, refund.refundNo(), callback.channelRefundNo(),
                    callback.amount(), callback.state().name(), true, digest,
                    "REJECTED", "回调金额与原退款微信金额不一致"
            );
            recordException(
                    refund.orderNo(),
                    refund.paymentPlanNo(),
                    callback.channelRefundNo(),
                    "REFUND_CALLBACK_AMOUNT_MISMATCH",
                    "退款回调金额与原退款构成不一致"
            );
            throw new BusinessException(ErrorCode.CONFLICT, "退款回调金额不一致");
        }
        int inserted = refundMapper.insertCallback(
                callbackNo,
                refund.refundNo(),
                callback.channelRefundNo(),
                callback.amount(),
                callback.state().name(),
                true,
                digest,
                "RECEIVED",
                "退款回调已接收"
        );
        if (inserted == 0) {
            return refundMapper.selectByRefundNo(refund.refundNo());
        }
        List<RefundTransactionRecord> attempts =
                refundMapper.selectAttempts(refund.refundNo());
        String attemptNo = attempts.isEmpty()
                ? null : attempts.get(attempts.size() - 1).attemptNo();
        applyChannelResult(
                refund.refundNo(),
                attemptNo,
                callback.channelRefundNo(),
                callback.state(),
                "退款渠道回调"
        );
        refundMapper.markCallbackProcessed(callbackNo);
        return refundMapper.selectByRefundNo(refund.refundNo());
    }

    public RefundOrderRecord applyChannelResult(
            String refundNo,
            String attemptNo,
            String channelRefundNo,
            PaymentGateway.RefundState state,
            String message
    ) {
        String safeMessage = message == null ? null
                : message.substring(0, Math.min(message.length(), 500));
        return transactionTemplate.execute(status -> {
            RefundOrderRecord refund = refundMapper.selectForUpdate(refundNo);
            if (refund == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND);
            }
            if (attemptNo != null) {
                refundMapper.updateAttempt(
                        attemptNo, state.name(), channelRefundNo, safeMessage
                );
            }
            if (state == PaymentGateway.RefundState.SUCCESS) {
                int changed = refundMapper.markRefundSuccess(refundNo, channelRefundNo);
                if (changed == 1) {
                    orderService.addRefundedAmount(refund.orderNo(), refund.amount());
                    commissionEventPort.recordRefundAdjustment(
                            refund.orderNo(), refund.refundNo(), refund.amount()
                    );
                }
            } else {
                refundMapper.markRefundNonSuccess(refundNo, state.name(), safeMessage);
                if (state == PaymentGateway.RefundState.UNKNOWN) {
                    recordException(
                            refund.orderNo(),
                            refund.paymentPlanNo(),
                            channelRefundNo,
                            "REFUND_RESULT_UNKNOWN",
                            safeMessage == null ? "退款渠道结果未知" : safeMessage
                    );
                } else if (state == PaymentGateway.RefundState.FAILED) {
                    recordException(
                            refund.orderNo(),
                            refund.paymentPlanNo(),
                            channelRefundNo,
                            "REFUND_CHANNEL_FAILED",
                            safeMessage == null ? "退款渠道处理失败" : safeMessage
                    );
                }
            }
            return refundMapper.selectByRefundNo(refundNo);
        });
    }

    public boolean matchesProcessedRefund(
            String orderNo,
            BigDecimal amount,
            String idempotencyKey
    ) {
        RefundOrderRecord existing = refundMapper.selectByIdempotency(idempotencyKey);
        return existing != null
                && orderNo.equals(existing.orderNo())
                && existing.amount().compareTo(amount) == 0
                && "SUCCESS".equals(existing.status());
    }

    public List<RefundOrderRecord> listForUser(long userId, String orderNo) {
        orderService.getForUser(userId, orderNo);
        return refundMapper.listByOrderNo(orderNo);
    }

    public List<RefundOrderRecord> listForAdmin(long operatorUserId, String orderNo) {
        OrderRecord order = orderService.get(orderNo);
        permissionService.requireAccess(
                operatorUserId, "payment:read", null, order.getVillageId(), null
        );
        return refundMapper.listByOrderNo(orderNo);
    }

    private void existingResult(
            RefundOrderRecord existing,
            String orderNo,
            BigDecimal amount
    ) {
        if (!orderNo.equals(existing.orderNo())
                || existing.amount().compareTo(amount) != 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "幂等键已用于其他退款请求");
        }
        if ("SUCCESS".equals(existing.status())) {
            return;
        }
        throw new BusinessException(
                ErrorCode.CONFLICT, "退款已存在，当前状态为 " + existing.status()
        );
    }

    private String nonSuccessMessage(PaymentGateway.RefundState state) {
        return switch (state) {
            case PROCESSING -> "退款渠道处理中，请稍后核实";
            case FAILED -> "退款渠道处理失败";
            case UNKNOWN -> "退款渠道结果未知，已登记异常待核实";
            default -> "退款渠道状态异常";
        };
    }

    private void recordException(
            String orderNo,
            String paymentPlanNo,
            String channelRefundNo,
            String type,
            String payload
    ) {
        String safePayload = payload == null ? null
                : payload.substring(0, Math.min(payload.length(), 500));
        paymentMapper.insertException(
                "PEX-" + UUID.randomUUID(),
                orderNo,
                paymentPlanNo,
                channelRefundNo,
                type,
                safePayload
        );
    }

    private String requiredText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "过长");
        }
        return normalized;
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
}
