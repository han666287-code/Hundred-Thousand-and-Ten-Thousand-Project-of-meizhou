package com.yunshangdongshi.finance.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.finance.domain.CommissionAccrualRecord;
import com.yunshangdongshi.finance.domain.CommissionAdjustmentRecord;
import com.yunshangdongshi.finance.persistence.CommissionAccrualMapper;
import com.yunshangdongshi.finance.persistence.CommissionAdjustmentMapper;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class CommissionAdjustmentService {
    private final PermissionService permissionService;
    private final OrderService orderService;
    private final CommissionAccrualMapper accrualMapper;
    private final CommissionAdjustmentMapper mapper;
    private final AuditService auditService;

    public CommissionAdjustmentService(
            PermissionService permissionService,
            OrderService orderService,
            CommissionAccrualMapper accrualMapper,
            CommissionAdjustmentMapper mapper,
            AuditService auditService
    ) {
        this.permissionService = permissionService;
        this.orderService = orderService;
        this.accrualMapper = accrualMapper;
        this.mapper = mapper;
        this.auditService = auditService;
    }

    public CommissionAccrualRecord accrual(
            long operatorUserId,
            String orderNo
    ) {
        OrderRecord order = orderService.get(orderNo);
        requireRead(operatorUserId, order.getVillageId());
        return accrualMapper.selectByOrderNo(orderNo);
    }

    public List<CommissionAdjustmentRecord> adjustments(
            long operatorUserId,
            String orderNo
    ) {
        OrderRecord order = orderService.get(orderNo);
        requireRead(operatorUserId, order.getVillageId());
        return mapper.listByOrderNo(orderNo);
    }

    @Transactional
    public AdjustmentResult confirm(
            long operatorUserId,
            String adjustmentNo,
            ConfirmRequest request
    ) {
        CommissionAdjustmentRecord adjustment =
                mapper.selectByAdjustmentNo(adjustmentNo);
        if (adjustment == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        OrderRecord order = orderService.get(adjustment.orderNo());
        permissionService.requireAccess(
                operatorUserId,
                "finance:commission:adjust",
                null,
                order.getVillageId(),
                null
        );
        CommissionAccrualRecord accrual =
                accrualMapper.selectByIdForUpdate(adjustment.accrualId());
        if (accrual == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "佣金计提记录不存在");
        }
        adjustment = mapper.selectByAdjustmentNo(adjustmentNo);
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "调整确认参数不能为空");
        }
        BigDecimal baseReduction = request.baseReduction();
        if (baseReduction == null || baseReduction.signum() < 0
                || baseReduction.scale() > 2) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "佣金基数减少额必须为非负数且最多两位小数"
            );
        }
        BigDecimal adjustmentAmount = request.adjustmentAmount();
        if (adjustmentAmount == null || adjustmentAmount.scale() > 10
                || adjustmentAmount.abs().compareTo(new BigDecimal("10000000000")) >= 0) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "佣金调整金额精度或范围不合法"
            );
        }
        String reason = required(request.reason(), "确认原因", 500);
        BigDecimal normalizedBaseReduction =
                baseReduction.setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal normalizedAdjustmentAmount =
                adjustmentAmount.setScale(10, RoundingMode.UNNECESSARY);
        if ("CONFIRMED".equals(adjustment.status())) {
            if (adjustment.baseReduction()
                    .compareTo(normalizedBaseReduction) != 0
                    || adjustment.adjustmentAmount()
                    .compareTo(normalizedAdjustmentAmount) != 0
                    || !reason.equals(adjustment.confirmReason())) {
                throw new BusinessException(
                        ErrorCode.CONFLICT, "佣金调整已确认且确认参数不一致"
                );
            }
            return new AdjustmentResult(adjustment, true);
        }
        BigDecimal confirmed = mapper.sumConfirmedBaseReduction(accrual.id());
        if (confirmed.add(baseReduction).compareTo(accrual.commissionBase()) > 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "累计佣金基数减少额超过原成交基数"
            );
        }
        if (mapper.confirm(
                adjustmentNo,
                normalizedBaseReduction,
                normalizedAdjustmentAmount,
                reason,
                operatorUserId,
                reason
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "佣金调整状态已变化");
        }
        auditService.record(
                operatorUserId,
                null,
                order.getVillageId(),
                "FINANCE",
                "CONFIRM_COMMISSION_ADJUSTMENT",
                "COMMISSION_ADJUSTMENT",
                adjustmentNo,
                "SUCCESS",
                reason
        );
        return new AdjustmentResult(
                mapper.selectByAdjustmentNo(adjustmentNo), false
        );
    }

    private void requireRead(long userId, long villageId) {
        permissionService.requireAccess(
                userId, "finance:commission:read", null, villageId, null
        );
    }

    private String required(String value, String name, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "过长");
        }
        return normalized;
    }

    public record ConfirmRequest(
            BigDecimal baseReduction,
            BigDecimal adjustmentAmount,
            String reason
    ) {
    }

    public record AdjustmentResult(
            CommissionAdjustmentRecord adjustment,
            boolean replayed
    ) {
    }
}
