package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.order.application.CommissionEventPort;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.domain.PaymentPlanRecord;
import com.yunshangdongshi.payment.persistence.PaymentMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentRecoveryService {
    private final PaymentMapper mapper;
    private final PaymentGateway gateway;
    private final OrderService orderService;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final CommissionEventPort commissionEventPort;
    private final TransactionTemplate transactionTemplate;
    private final int timeoutMinutes;

    public PaymentRecoveryService(
            PaymentMapper mapper,
            PaymentGateway gateway,
            OrderService orderService,
            PermissionService permissionService,
            AuditService auditService,
            CommissionEventPort commissionEventPort,
            PlatformTransactionManager transactionManager,
            @Value("${app.payment.timeout-minutes:15}") int timeoutMinutes
    ) {
        this.mapper = mapper;
        this.gateway = gateway;
        this.orderService = orderService;
        this.permissionService = permissionService;
        this.auditService = auditService;
        this.commissionEventPort = commissionEventPort;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.timeoutMinutes = timeoutMinutes;
    }

    public RecoveryResult verifyExpiredPayment(String paymentPlanNo) {
        RecoveryResult result = transactionTemplate.execute(status -> processPlan(paymentPlanNo));
        if (result == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "支付核实未返回结果");
        }
        return result;
    }

    public RecoverySummary verifyExpiredPayments(
            long operatorUserId,
            int limit,
            String reason
    ) {
        requireFundOperate(operatorUserId);
        return verifyExpiredPlans(operatorUserId, limit, reason);
    }

    public RecoverySummary verifyExpiredPaymentsSystem(
            int limit,
            String reason
    ) {
        return verifyExpiredPlans(null, limit, reason);
    }

    private RecoverySummary verifyExpiredPlans(
            Long operatorUserId,
            int limit,
            String reason
    ) {
        String changeReason = requiredReason(reason);
        int size = Math.min(Math.max(limit, 1), 200);
        LocalDateTime cutoff = mapper.currentTimestamp().minusMinutes(timeoutMinutes);
        List<PaymentPlanRecord> plans = mapper.selectExpiredPendingPlans(cutoff, size);
        int recovered = 0;
        int closed = 0;
        int pending = 0;
        int unknown = 0;
        int skipped = 0;
        for (PaymentPlanRecord plan : plans) {
            RecoveryResult result = transactionTemplate.execute(status -> processPlan(plan.paymentPlanNo()));
            if (result == null) {
                unknown++;
                continue;
            }
            switch (result.state()) {
                case RECOVERED -> recovered++;
                case CLOSED -> closed++;
                case PENDING -> pending++;
                case UNKNOWN -> unknown++;
                case SKIPPED -> skipped++;
            }
        }
        RecoverySummary summary = new RecoverySummary(
                plans.size(), recovered, closed, pending, unknown, skipped
        );
        auditService.record(
                operatorUserId,
                null,
                null,
                "PAYMENT",
                "VERIFY_EXPIRED_PAYMENTS",
                "PAYMENT_RECOVERY",
                "LIMIT=" + size,
                "SUCCESS",
                changeReason
        );
        return summary;
    }

    public List<PaymentMapper.PaymentExceptionRecord> listExceptions(long operatorUserId, String status, int limit) {
        requirePaymentRead(operatorUserId);
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim();
        return mapper.selectExceptions(normalizedStatus, Math.min(Math.max(limit, 1), 200));
    }

    @Transactional
    public void resolveException(long operatorUserId, String exceptionNo, String resolution) {
        requireFundOperate(operatorUserId);
        String changeReason = requiredReason(resolution);
        if (mapper.resolveException(exceptionNo, changeReason) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "支付异常单不存在或已处理");
        }
        auditService.record(
                operatorUserId,
                null,
                null,
                "PAYMENT",
                "RESOLVE_PAYMENT_EXCEPTION",
                "PAYMENT_EXCEPTION",
                exceptionNo,
                "SUCCESS",
                changeReason
        );
    }

    private RecoveryResult processPlan(String paymentPlanNo) {
        PaymentPlanRecord plan = mapper.selectPlan(paymentPlanNo);
        if (plan == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"PENDING".equals(plan.status())) {
            return new RecoveryResult(paymentPlanNo, RecoveryState.SKIPPED, "支付计划状态为 " + plan.status());
        }
        LocalDateTime createdAt = mapper.selectPlanCreatedAt(paymentPlanNo);
        LocalDateTime now = mapper.currentTimestamp();
        if (createdAt != null && createdAt.plusMinutes(timeoutMinutes).isAfter(now)) {
            return new RecoveryResult(paymentPlanNo, RecoveryState.SKIPPED, "支付计划尚未到核实时间");
        }
        String channelTransactionNo = mapper.selectChannelTransactionNo(paymentPlanNo);
        PaymentGateway.QueryResult queryResult;
        try {
            queryResult = gateway.query(plan.orderNo(), channelTransactionNo);
        } catch (RuntimeException exception) {
            recordException(plan, channelTransactionNo, "CHANNEL_QUERY_FAILED", exception.getMessage());
            return new RecoveryResult(paymentPlanNo, RecoveryState.UNKNOWN, "渠道查询失败，未释放订单");
        }
        if (queryResult == null || queryResult.state() == null
                || queryResult.state() == PaymentGateway.PaymentState.UNKNOWN) {
            recordException(plan, channelTransactionNo, "CHANNEL_STATE_UNKNOWN",
                    queryResult == null ? null : queryResult.message());
            return new RecoveryResult(paymentPlanNo, RecoveryState.UNKNOWN, "渠道状态未知，未释放订单");
        }
        if (queryResult.state() == PaymentGateway.PaymentState.PENDING) {
            return new RecoveryResult(paymentPlanNo, RecoveryState.PENDING, "渠道仍待支付");
        }
        if (queryResult.state() == PaymentGateway.PaymentState.SUCCESS) {
            BigDecimal expectedAmount = mapper.selectComponentAmount(
                    plan.paymentPlanNo(), "WECHAT"
            );
            if (expectedAmount == null) {
                expectedAmount = plan.amount();
            }
            if (queryResult.amount() == null
                    || queryResult.amount().compareTo(expectedAmount) != 0) {
                recordException(plan, channelTransactionNo, "AMOUNT_MISMATCH", "渠道金额与支付计划不一致");
                return new RecoveryResult(paymentPlanNo, RecoveryState.UNKNOWN, "渠道金额不一致，未释放订单");
            }
            mapper.markTransactionSuccess(channelTransactionNo, "query:" + queryResult.message());
            mapper.markComponentSuccess(
                    plan.paymentPlanNo(),
                    "WECHAT",
                    channelTransactionNo,
                    "WEIXIN 主动查询成功"
            );
            if (mapper.countPendingComponents(plan.paymentPlanNo()) > 0) {
                return new RecoveryResult(
                        paymentPlanNo, RecoveryState.PENDING, "其他支付构成仍待确认"
                );
            }
            if (mapper.markPlanPaid(paymentPlanNo) == 1) {
                if (orderService.markPaid(plan.orderNo(), plan.amount())) {
                    commissionEventPort.accruePaidOrder(
                            plan.orderNo(),
                            plan.wechatAmount(),
                            plan.virtualCurrencyAmount()
                    );
                    return new RecoveryResult(
                            paymentPlanNo, RecoveryState.RECOVERED, "渠道已成功，已恢复支付状态"
                    );
                }
                recordException(
                        plan,
                        channelTransactionNo,
                        "LATE_PAYMENT_SUCCESS",
                        "渠道成功时订单已取消，需人工核对退款"
                );
                return new RecoveryResult(
                        paymentPlanNo, RecoveryState.UNKNOWN, "渠道成功但订单已取消，需人工核对"
                );
            }
            recordException(plan, channelTransactionNo, "PAYMENT_STATE_CONFLICT", "渠道成功但支付计划状态更新失败");
            return new RecoveryResult(paymentPlanNo, RecoveryState.UNKNOWN, "支付状态冲突，需人工核对");
        }
        mapper.markTransactionClosed(channelTransactionNo, "query:" + queryResult.message());
        mapper.markComponentClosed(
                paymentPlanNo, "WECHAT", "渠道查询已关闭"
        );
        if (mapper.markPlanClosed(paymentPlanNo) == 1) {
            orderService.cancel(plan.orderNo(), "支付超时且渠道已关闭");
            verifyAfterCancellation(plan, channelTransactionNo);
            return new RecoveryResult(paymentPlanNo, RecoveryState.CLOSED, "渠道已关闭，订单已取消并释放库存");
        }
        return new RecoveryResult(paymentPlanNo, RecoveryState.SKIPPED, "支付计划状态已变化");
    }

    private void verifyAfterCancellation(
            PaymentPlanRecord plan,
            String channelTransactionNo
    ) {
        try {
            PaymentGateway.QueryResult afterQuery = gateway.query(
                    plan.orderNo(),
                    channelTransactionNo
            );
            if (afterQuery == null || afterQuery.state() == null
                    || afterQuery.state() == PaymentGateway.PaymentState.UNKNOWN) {
                recordException(
                        plan,
                        channelTransactionNo,
                        "POST_CANCEL_RECHECK_UNKNOWN",
                        afterQuery == null ? null : afterQuery.message()
                );
                return;
            }
            if (afterQuery.state() == PaymentGateway.PaymentState.SUCCESS) {
                recordException(
                        plan,
                        channelTransactionNo,
                        "POST_CANCEL_LATE_PAYMENT_SUCCESS",
                        "取消后复核发现渠道成功，amount="
                                + afterQuery.amount()
                );
                return;
            }
            if (afterQuery.state() != PaymentGateway.PaymentState.CLOSED) {
                recordException(
                        plan,
                        channelTransactionNo,
                        "POST_CANCEL_STATE_CONFLICT",
                        "取消后渠道状态=" + afterQuery.state()
                );
            }
        } catch (RuntimeException exception) {
            recordException(
                    plan,
                    channelTransactionNo,
                    "POST_CANCEL_RECHECK_FAILED",
                    exception.getMessage()
            );
        }
    }

    private void recordException(
            PaymentPlanRecord plan,
            String channelTransactionNo,
            String type,
            String payload
    ) {
        String safePayload = payload == null ? null : payload.substring(0, Math.min(payload.length(), 500));
        mapper.insertException(
                "PEX-" + UUID.randomUUID(),
                plan.orderNo(),
                plan.paymentPlanNo(),
                channelTransactionNo,
                type,
                safePayload
        );
    }

    private void requirePaymentRead(long operatorUserId) {
        permissionService.requireAccess(operatorUserId, "payment:read", null, null, null);
    }

    private void requireFundOperate(long operatorUserId) {
        permissionService.requireAccess(
                operatorUserId, "payment:fund:operate", null, null, null
        );
    }

    private String requiredReason(String value) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "操作原因不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > 500) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "操作原因过长");
        }
        return normalized;
    }

    public enum RecoveryState {
        RECOVERED,
        CLOSED,
        PENDING,
        UNKNOWN,
        SKIPPED
    }

    public record RecoveryResult(String paymentPlanNo, RecoveryState state, String message) {
    }

    public record RecoverySummary(int checked, int recovered, int closed, int pending, int unknown, int skipped) {
    }
}
