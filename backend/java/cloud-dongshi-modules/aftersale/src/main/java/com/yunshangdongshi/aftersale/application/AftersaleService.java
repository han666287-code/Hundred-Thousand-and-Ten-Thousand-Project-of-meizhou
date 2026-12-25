package com.yunshangdongshi.aftersale.application;

import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
import com.yunshangdongshi.aftersale.persistence.AftersaleMapper;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.inventory.application.InventoryService;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderItemRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.application.PaymentService;
import com.yunshangdongshi.village.application.VillageOperationalAccessService;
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
    private final InventoryService inventoryService;
    private final AftersaleEvidenceService evidenceService;
    private final AftersaleActionService actionService;
    private final VillageOperationalAccessService operationalAccess;

    public AftersaleService(
            AftersaleMapper mapper,
            OrderService orderService,
            PaymentService paymentService,
            PermissionService permissionService,
            InventoryService inventoryService,
            AftersaleEvidenceService evidenceService,
            AftersaleActionService actionService,
            VillageOperationalAccessService operationalAccess
    ) {
        this.mapper = mapper;
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.permissionService = permissionService;
        this.inventoryService = inventoryService;
        this.evidenceService = evidenceService;
        this.actionService = actionService;
        this.operationalAccess = operationalAccess;
    }

    @Transactional
    public AftersaleRecord create(
            long userId,
            String orderNo,
            long orderItemId,
            String type,
            String reason,
            List<String> evidenceFileNos
    ) {
        OrderRecord order = orderService.get(orderNo);
        if (order.getUserId() != userId || !TYPES.contains(type) || reason == null || reason.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "售后申请不合法");
        }
        orderService.getItem(orderNo, orderItemId);
        if (mapper.countPendingByOrderItem(orderItemId) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该订单商品已有待处理售后单");
        }
        if ("COMPENSATION".equals(type)
                && mapper.countCompletedCompensationByOrderItem(orderItemId) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该订单商品已完成补偿，不能重复补偿");
        }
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
        evidenceService.attachInitialEvidence(record, userId, evidenceFileNos);
        actionService.record(record, userId, "CREATE", null, "PENDING", reason.trim());
        return enrich(mapper.select(record.getAftersaleNo()));
    }

    public List<AftersaleRecord> listForUser(long userId, int limit) {
        return mapper.listByUser(userId, Math.min(Math.max(limit, 1), 100)).stream()
                .map(this::enrich)
                .toList();
    }

    public List<AftersaleRecord> listForAdmin(long operatorUserId, long villageId, String status, int limit) {
        permissionService.requireAccess(operatorUserId, "aftersale:manage", null, villageId, null);
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim();
        return mapper.listByVillage(
                villageId, normalizedStatus, Math.min(Math.max(limit, 1), 100)
        ).stream().map(this::enrich).toList();
    }

    @Transactional
    public void withdraw(long userId, String aftersaleNo) {
        AftersaleRecord record = mapper.select(aftersaleNo);
        if (record == null || record.getUserId() == null || record.getUserId() != userId) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if ("REVOKED".equals(record.getStatus())) {
            return;
        }
        if (!Set.of("PENDING", "WAITING_SUPPLEMENT").contains(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后处理中或已完成后不能直接撤销");
        }
        String fromStatus = record.getStatus();
        if (mapper.withdraw(aftersaleNo, userId) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "撤销售后失败");
        }
        actionService.record(
                record, userId, "WITHDRAW", fromStatus, "REVOKED", "用户撤销售后申请"
        );
    }

    @Transactional
    public void processRefund(
            long operatorUserId,
            String aftersaleNo,
            BigDecimal amount,
            String idempotencyKey
    ) {
        AftersaleRecord record = requireManagedRecord(operatorUserId, aftersaleNo);
        if (!"RETURN_REFUND".equals(record.getAftersaleType())) {
            throw new BusinessException(ErrorCode.CONFLICT, "当前售后类型不支持退款处理");
        }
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
        evidenceService.assertReadyForProcessing(record);
        OrderItemRecord item = orderService.getItem(record.getOrderNo(), record.getOrderItemId());
        if (amount.compareTo(item.getSubtotal()) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "退款金额超过售后商品可退金额");
        }
        paymentService.refund(
                record.getOrderNo(), record.getAftersaleNo(), amount, idempotencyKey
        );
        if (mapper.complete(
                aftersaleNo, "RETURN_REFUND", "退货退款完成",
                null, null, null, null, operatorUserId
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后单状态更新失败");
        }
        actionService.record(
                record, operatorUserId, "COMPLETE",
                "PENDING", "COMPLETED", "退货退款完成"
        );
    }

    @Transactional
    public void processReissue(long operatorUserId, String aftersaleNo, int quantity, String remark) {
        processOutbound(operatorUserId, aftersaleNo, "REISSUE", quantity, remark);
    }

    @Transactional
    public void processExchange(long operatorUserId, String aftersaleNo, int quantity, String remark) {
        processOutbound(operatorUserId, aftersaleNo, "EXCHANGE", quantity, remark);
    }

    @Transactional
    public void processCompensation(
            long operatorUserId,
            String aftersaleNo,
            BigDecimal amount,
            String problemLevel,
            String compensationBasis,
            String negotiatedResult,
            String remark,
            String idempotencyKey
    ) {
        AftersaleRecord record = requireManagedRecord(operatorUserId, aftersaleNo);
        if (!"COMPENSATION".equals(record.getAftersaleType())) {
            throw new BusinessException(ErrorCode.CONFLICT, "当前售后类型不支持商品补偿");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "补偿金额不合法");
        }
        if (isBlank(problemLevel) || isBlank(compensationBasis) || isBlank(negotiatedResult)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商品补偿必须记录问题等级、计算依据和协商结果");
        }
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "缺少补偿幂等键");
        }
        if ("COMPLETED".equals(record.getStatus())) {
            if (paymentService.matchesProcessedRefund(record.getOrderNo(), amount, idempotencyKey)) {
                return;
            }
            throw new BusinessException(ErrorCode.CONFLICT, "售后单已完成，不能重复补偿");
        }
        if (!"PENDING".equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后单当前状态不可补偿");
        }
        evidenceService.assertReadyForProcessing(record);
        OrderItemRecord item = orderService.getItem(record.getOrderNo(), record.getOrderItemId());
        if (amount.compareTo(item.getSubtotal()) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "补偿金额超过售后商品可退金额");
        }
        paymentService.refund(
                record.getOrderNo(), record.getAftersaleNo(), amount, idempotencyKey
        );
        String summary = isBlank(remark) ? negotiatedResult.trim() : negotiatedResult.trim() + "；" + remark.trim();
        if (mapper.complete(
                aftersaleNo, "COMPENSATION", summary,
                amount, compensationBasis.trim(), negotiatedResult.trim(),
                problemLevel.trim(), operatorUserId
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后单状态更新失败");
        }
        actionService.record(
                record, operatorUserId, "COMPLETE",
                "PENDING", "COMPLETED", summary
        );
    }

    @Transactional
    public void confirmResult(long userId, String aftersaleNo) {
        AftersaleRecord record = mapper.select(aftersaleNo);
        if (record == null || record.getUserId() == null || record.getUserId() != userId) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"COMPLETED".equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后尚未完成，不能确认处理结果");
        }
        if ("OPEN".equals(record.getDisputeStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后结果存在待协调异议，不能直接确认");
        }
        if (Boolean.TRUE.equals(record.getUserConfirmed())) {
            return;
        }
        if (mapper.confirm(aftersaleNo, userId) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后结果确认失败");
        }
        actionService.record(
                record, userId, "CONFIRM_RESULT",
                "COMPLETED", "COMPLETED", "用户确认处理结果"
        );
    }

    private void processOutbound(
            long operatorUserId,
            String aftersaleNo,
            String expectedType,
            int quantity,
            String remark
    ) {
        AftersaleRecord record = requireManagedRecord(operatorUserId, aftersaleNo);
        if (!expectedType.equals(record.getAftersaleType())) {
            throw new BusinessException(ErrorCode.CONFLICT, "当前售后类型不支持该处理方式");
        }
        if (quantity <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "出库数量不合法");
        }
        if ("COMPLETED".equals(record.getStatus())) {
            AftersaleMapper.OutboundRecord existing = mapper.selectOutbound(aftersaleNo, expectedType);
            if (existing != null && existing.getQuantity() == quantity) {
                return;
            }
            throw new BusinessException(ErrorCode.CONFLICT, "售后单已完成，不能重复出库");
        }
        if (!"PENDING".equals(record.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后单当前状态不可出库");
        }
        evidenceService.assertReadyForProcessing(record);
        OrderItemRecord item = orderService.getItem(record.getOrderNo(), record.getOrderItemId());
        String summary = (isBlank(remark) ? expectedType : expectedType + "：" + remark.trim());
        inventoryService.aftersaleOutbound(
                aftersaleNo, record.getVillageId(), item.getProductId(), quantity, operatorUserId, summary
        );
        mapper.insertOutbound(
                "OUT-" + UUID.randomUUID(), aftersaleNo, record.getOrderNo(), record.getVillageId(),
                item.getProductId(), expectedType, quantity, operatorUserId, remark
        );
        if (mapper.complete(
                aftersaleNo, expectedType, summary,
                null, null, null, null, operatorUserId
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后单状态更新失败");
        }
        actionService.record(
                record, operatorUserId, "COMPLETE",
                "PENDING", "COMPLETED", summary
        );
    }

    private AftersaleRecord enrich(AftersaleRecord record) {
        record.setEvidence(evidenceService.list(record.getAftersaleNo()));
        record.setActions(actionService.list(record.getAftersaleNo()));
        return record;
    }

    private AftersaleRecord requireManagedRecord(long operatorUserId, String aftersaleNo) {
        AftersaleRecord record = mapper.select(aftersaleNo);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        operationalAccess.requireOperate(
                operatorUserId, "aftersale:manage", record.getVillageId()
        );
        return record;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
