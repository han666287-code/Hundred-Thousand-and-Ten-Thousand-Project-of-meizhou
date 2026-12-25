package com.yunshangdongshi.finance.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.finance.domain.CommissionAccrualRecord;
import com.yunshangdongshi.finance.domain.CommissionAdjustmentRecord;
import com.yunshangdongshi.finance.persistence.CommissionAccrualMapper;
import com.yunshangdongshi.finance.persistence.CommissionAdjustmentMapper;
import com.yunshangdongshi.order.application.CommissionEventPort;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderRecord;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
public class CommissionAccrualService implements CommissionEventPort {
    private final OrderService orderService;
    private final CommissionAccrualMapper accrualMapper;
    private final CommissionAdjustmentMapper adjustmentMapper;

    public CommissionAccrualService(
            OrderService orderService,
            CommissionAccrualMapper accrualMapper,
            CommissionAdjustmentMapper adjustmentMapper
    ) {
        this.orderService = orderService;
        this.accrualMapper = accrualMapper;
        this.adjustmentMapper = adjustmentMapper;
    }

    @Override
    @Transactional
    public void accruePaidOrder(
            String orderNo,
            BigDecimal planWechatAmount,
            BigDecimal planVirtualCurrencyAmount
    ) {
        if (accrualMapper.selectByOrderNo(orderNo) != null) {
            return;
        }
        OrderRecord order = orderService.get(orderNo);
        if ("UNPAID".equals(order.getPaymentStatus())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "未支付订单不能计提佣金"
            );
        }
        BigDecimal wechat = nonNegative(
                planWechatAmount == null ? BigDecimal.ZERO : planWechatAmount,
                "微信支付金额"
        );
        BigDecimal virtual = nonNegative(
                planVirtualCurrencyAmount == null
                        ? BigDecimal.ZERO : planVirtualCurrencyAmount,
                "虚拟币支付金额"
        );
        if (wechat.add(virtual).compareTo(order.getPayAmount()) != 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "支付构成与订单应付金额不一致"
            );
        }
        if (virtual.compareTo(order.getTotalAmount()) > 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "虚拟币抵扣超过商品金额"
            );
        }
        BigDecimal productVirtual = virtual.setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal productWechat = order.getTotalAmount().subtract(productVirtual);
        BigDecimal base = order.getTotalAmount();
        boolean configured = order.getCommissionRuleVersionId() != null
                && order.getCommissionRate() != null;
        BigDecimal accrued = configured
                ? base.multiply(order.getCommissionRate())
                        .setScale(10, RoundingMode.UNNECESSARY)
                : null;
        try {
            accrualMapper.insert(
                    "CAC-" + UUID.randomUUID(),
                    orderNo,
                    order.getVillageId(),
                    configured ? order.getCommissionRuleVersionId() : null,
                    configured ? order.getCommissionRate() : null,
                    productWechat,
                    productVirtual,
                    base,
                    accrued,
                    configured ? "CALCULATED" : "RATE_UNCONFIGURED"
            );
        } catch (DuplicateKeyException ignored) {
            // 同一订单的并发回调只保留一条计提记录。
        }
    }

    @Override
    @Transactional
    public void recordRefundAdjustment(
            String orderNo,
            String refundNo,
            BigDecimal refundAmount
    ) {
        BigDecimal amount = nonNegative(refundAmount, "退款金额");
        if (amount.signum() == 0) {
            return;
        }
        if (adjustmentMapper.selectRefundAdjustment(orderNo, refundNo) != null) {
            return;
        }
        CommissionAccrualRecord accrual = accrualMapper.selectByOrderNo(orderNo);
        if (accrual == null) {
            return;
        }
        adjustmentMapper.insertPendingRefund(
                "CAD-" + UUID.randomUUID(),
                accrual.id(),
                orderNo,
                refundNo,
                amount
        );
    }

    private BigDecimal nonNegative(BigDecimal value, String name) {
        if (value.signum() < 0) {
            throw new BusinessException(ErrorCode.CONFLICT, name + "不能为负数");
        }
        return value;
    }
}
