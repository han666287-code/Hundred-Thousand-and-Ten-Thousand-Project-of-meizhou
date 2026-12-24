package com.yunshangdongshi.aftersale.application;

import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
import com.yunshangdongshi.aftersale.persistence.AftersaleMapper;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderItemRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.application.PaymentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AftersaleService {
    private static final Set<String> TYPES = Set.of("RETURN_REFUND", "EXCHANGE", "REISSUE", "COMPENSATION");
    private final AftersaleMapper mapper;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final PermissionService permissionService;

    public AftersaleService(
            AftersaleMapper mapper,
            OrderService orderService,
            PaymentService paymentService,
            PermissionService permissionService
    ) {
        this.mapper = mapper;
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.permissionService = permissionService;
    }

    public List<AftersaleRecord> listForUser(long userId, int limit) {
        return mapper.listByUser(userId, Math.min(Math.max(limit, 1), 100));
    }
    public List<AftersaleRecord> listForAdmin(long operatorUserId, long villageId, String status, int limit) {
        permissionService.requireAccess(operatorUserId, "aftersale:manage", null, villageId, null);
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim();
        return mapper.listByVillage(villageId, normalizedStatus, Math.min(Math.max(limit, 1), 100));
    }
    @Transactional
    public AftersaleRecord create(long userId, String orderNo, long orderItemId, String type, String reason) {
        OrderRecord order = orderService.get(orderNo);
        if (order.getUserId() != userId || !TYPES.contains(type) || reason == null || reason.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "售后申请不合法");
        }
        orderService.getItem(orderNo, orderItemId);
        AftersaleRecord record = new AftersaleRecord();
        record.setAftersaleNo("AFT-" + UUID.randomUUID());
        record.setOrderNo(orderNo);
        record.setOrderItemId(orderItemId);
        record.setVillageId(order.getVillageId());
        record.setUserId(userId);
        record.setAftersaleType(type);
        record.setReason(reason);
        record.setStatus("PENDING");
        mapper.insert(record);
        return record;
    }

    @Transactional
    public void processRefund(
            long operatorUserId,
            String aftersaleNo,
            BigDecimal amount,
            String idempotencyKey
    ) {
        AftersaleRecord record = mapper.select(aftersaleNo);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        permissionService.requireAccess(operatorUserId, "aftersale:manage", null, record.getVillageId(), null);
        if (amount == null || amount.signum() <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "退款金额不合法");
        }
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "缺少退款幂等键");
        }
        if ("COMPLETED".equals(record.getStatus())) {
            if (paymentService.matchesProcessedRefund(record.getOrderNo(), amount, idempotencyKey)) {
                return;
            }
            throw new BusinessException(ErrorCode.CONFLICT, "售后单已完成，不能再次退款");
        }
        if (!"PENDING".equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后单当前状态不可退款");
        }
        OrderItemRecord item = orderService.getItem(record.getOrderNo(), record.getOrderItemId());
        if (amount.compareTo(item.getSubtotal()) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "退款金额超过售后商品可退金额");
        }
        paymentService.refund(record.getOrderNo(), amount, idempotencyKey);
        mapper.updateStatus(aftersaleNo, "COMPLETED");
    }
}


