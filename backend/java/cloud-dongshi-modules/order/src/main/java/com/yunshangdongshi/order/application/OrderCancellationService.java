package com.yunshangdongshi.order.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.order.domain.OrderCancellationRequestRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.order.persistence.OrderCancellationMapper;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.village.application.VillageOperationalAccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class OrderCancellationService {
    private final OrderCancellationMapper mapper;
    private final OrderService orderService;
    private final PermissionService permissionService;
    private final OrderRefundPort refundPort;
    private final VillageOperationalAccessService operationalAccess;

    public OrderCancellationService(
            OrderCancellationMapper mapper,
            OrderService orderService,
            PermissionService permissionService,
            OrderRefundPort refundPort,
            VillageOperationalAccessService operationalAccess
    ) {
        this.mapper = mapper;
        this.orderService = orderService;
        this.permissionService = permissionService;
        this.refundPort = refundPort;
        this.operationalAccess = operationalAccess;
    }

    @Transactional
    public OrderCancellationRequestRecord request(
            long userId,
            String orderNo,
            String idempotencyKey,
            String reason
    ) {
        String key = requiredText(idempotencyKey, "幂等键", 100);
        String normalizedReason = requiredText(reason, "取消原因", 500);
        OrderCancellationRequestRecord existing = mapper.selectByIdempotency(userId, key);
        if (existing != null) {
            if (!orderNo.equals(existing.orderNo())
                    || !normalizedReason.equals(existing.reason())) {
                throw new BusinessException(ErrorCode.CONFLICT, "幂等键已用于其他取消申请");
            }
            return existing;
        }
        OrderRecord order = orderService.getForUserForUpdate(userId, orderNo);
        requireCancellable(order);
        if (mapper.countPending(orderNo) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单已有待处理的取消申请");
        }
        String requestNo = "OCR-" + UUID.randomUUID();
        mapper.insert(
                requestNo, orderNo, userId, order.getVillageId(),
                normalizedReason, key
        );
        orderService.recordHistory(
                order.getId(), order.getOrderStatus(), order.getOrderStatus(),
                "CANCEL_REQUESTED", requestNo, userId, normalizedReason
        );
        return mapper.selectByRequestNo(requestNo);
    }

    public List<OrderCancellationRequestRecord> listForUser(long userId, String orderNo) {
        orderService.getForUser(userId, orderNo);
        return mapper.listByOrderNo(orderNo);
    }

    public List<OrderCancellationRequestRecord> listForAdmin(
            long operatorUserId,
            Long villageId,
            String status,
            int limit
    ) {
        String normalizedStatus = normalizeStatus(status);
        int normalizedLimit = Math.min(Math.max(limit, 1), 200);
        if (villageId != null) {
            permissionService.requireAccess(
                    operatorUserId, "order:manage", null, villageId, null
            );
            return mapper.listForAdmin(
                    villageId, null, null, normalizedStatus, normalizedLimit
            );
        }
        PermissionService.VillageAccessScope scope =
                permissionService.villageAccessScope(operatorUserId, "order:manage");
        if (scope.allVillages()) {
            return mapper.listForAdmin(
                    null, null, scope.deniedVillageIds(),
                    normalizedStatus, normalizedLimit
            );
        }
        if (scope.allowedVillageIds().isEmpty()) {
            return List.of();
        }
        return mapper.listForAdmin(
                null, scope.allowedVillageIds(), scope.deniedVillageIds(),
                normalizedStatus, normalizedLimit
        );
    }

    @Transactional
    public OrderCancellationRequestRecord decide(
            long operatorUserId,
            String requestNo,
            Decision decision,
            String handlingNote
    ) {
        OrderCancellationRequestRecord request = mapper.selectForUpdate(requestNo);
        if (request == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        operationalAccess.requireOperate(
                operatorUserId, "order:manage", request.villageId()
        );
        if (!"PENDING".equals(request.status())) {
            throw new BusinessException(ErrorCode.CONFLICT, "取消申请已处理");
        }
        if (decision == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "处理决定不能为空");
        }
        String note = requiredText(handlingNote, "处理说明", 500);
        OrderRecord order = orderService.getForUpdate(request.orderNo());
        requireCancellable(order);
        if (decision == Decision.REJECT) {
            if (mapper.reject(requestNo, operatorUserId, note) != 1) {
                throw new BusinessException(ErrorCode.CONFLICT, "取消申请状态已变化");
            }
            orderService.recordHistory(
                    order.getId(), order.getOrderStatus(), order.getOrderStatus(),
                    "CANCEL_REJECTED", requestNo, operatorUserId, note
            );
            return mapper.selectByRequestNo(requestNo);
        }

        refundPort.refundFullOrder(
                order.getOrderNo(),
                order.getPaidAmount(),
                "CANCEL-" + requestNo
        );
        orderService.cancelPaidAfterRefund(order.getOrderNo(), operatorUserId, note);
        if (mapper.approve(requestNo, operatorUserId, note) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "取消申请状态已变化");
        }
        return mapper.selectByRequestNo(requestNo);
    }

    private void requireCancellable(OrderRecord order) {
        if (!"PAID".equals(order.getOrderStatus())
                || !"PAID".equals(order.getPaymentStatus())
                || !"NOT_SHIPPED".equals(order.getDeliveryStatus())
                || order.getRefundedAmount().compareTo(BigDecimal.ZERO) != 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "仅已支付且未发货、未发生退款的订单可申请取消"
            );
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim();
        if (!List.of("PENDING", "APPROVED", "REJECTED").contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "取消申请状态不合法");
        }
        return normalized;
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

    public enum Decision {
        APPROVE,
        REJECT
    }
}
