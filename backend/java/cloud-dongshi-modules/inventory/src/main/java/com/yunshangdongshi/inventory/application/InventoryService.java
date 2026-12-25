package com.yunshangdongshi.inventory.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.inventory.domain.InventoryStock;
import com.yunshangdongshi.inventory.domain.InventoryWarningView;
import com.yunshangdongshi.inventory.persistence.InventoryMapper;
import com.yunshangdongshi.infrastructure.transaction.TransactionRetryExecutor;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class InventoryService {
    private final InventoryMapper mapper;
    private final PermissionService permissionService;
    private final TransactionRetryExecutor transactionRetryExecutor;

    public InventoryService(
            InventoryMapper mapper,
            PermissionService permissionService,
            TransactionRetryExecutor transactionRetryExecutor
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.transactionRetryExecutor = transactionRetryExecutor;
    }

    public List<InventoryStock> list(long userId, Long villageId) {
        permissionService.requireAccess(userId, "inventory:read", null, villageId, null);
        return mapper.list(villageId);
    }

    public List<InventoryWarningView> listWarnings(long userId, Long villageId) {
        permissionService.requireAccess(userId, "inventory:read", null, villageId, null);
        return mapper.listWarnings(villageId);
    }

    public int availableQuantity(long villageId, long productId) {
        InventoryStock stock = mapper.selectByProduct(productId, villageId);
        return stock == null ? 0 : stock.getAvailableQuantity();
    }

    @Transactional
    public void adjust(long userId, long villageId, long productId, int quantity, Integer warning, String reason) {
        permissionService.requireAccess(userId, "inventory:manage", null, villageId, null);
        if (quantity == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "库存调整量不能为 0");
        }
        InventoryStock before = mapper.selectForUpdate(productId);
        int beforeQuantity = before == null ? 0 : before.getAvailableQuantity();
        if (before != null && before.getVillageId() != villageId) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (beforeQuantity + quantity < 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "库存不能为负数");
        }
        if (before == null) {
            mapper.insertStock(villageId, productId, quantity, warning);
        } else if (mapper.updateStock(
                villageId, productId, beforeQuantity + quantity, warning
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "库存调整状态更新失败");
        }
        InventoryStock after = mapper.selectForUpdate(productId);
        if (after == null || after.getAvailableQuantity() < 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "库存不能为负数");
        }
        mapper.insertLedger(
                villageId, productId, "ADJUST", "ADJ-" + UUID.randomUUID(), "ADJUST",
                quantity, beforeQuantity, after.getAvailableQuantity(), userId, reason
        );
    }

    public void reserve(String orderNo, long villageId, long productId, int quantity, LocalDateTime expiresAt) {
        boolean inOuterTransaction = TransactionSynchronizationManager.isActualTransactionActive();
        try {
            transactionRetryExecutor.execute(() ->
                    reserveInTransaction(orderNo, villageId, productId, quantity, expiresAt)
            );
        } catch (PessimisticLockingFailureException exception) {
            if (inOuterTransaction) {
                throw exception;
            }
            throw new BusinessException(ErrorCode.CONFLICT, "库存并发冲突，请稍后重试");
        }
    }

    private void reserveInTransaction(
            String orderNo,
            long villageId,
            long productId,
            int quantity,
            LocalDateTime expiresAt
    ) {
        if (mapper.reserveAtomic(productId, villageId, quantity) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "库存不足");
        }
        InventoryStock after = mapper.selectForUpdate(productId);
        mapper.insertReservation(
                "RES-" + UUID.randomUUID(), orderNo, villageId, productId, quantity, expiresAt
        );
        mapper.insertLedger(
                villageId, productId, "ORDER", orderNo, "RESERVE",
                -quantity, after.getAvailableQuantity() + quantity, after.getAvailableQuantity(),
                null, "订单库存预占"
        );
    }

    @Transactional
    public void confirmOrder(String orderNo) {
        for (var reservation : mapper.reservationsForUpdate(orderNo)) {
            if (!"LOCKED".equals(reservation.getStatus())) {
                continue;
            }
            if (mapper.confirm(reservation.getProductId(), reservation.getQuantity()) != 1) {
                throw new BusinessException(ErrorCode.CONFLICT, "库存确认失败");
            }
            mapper.transitionReservation(reservation.getId(), "LOCKED", "CONFIRMED");
        }
    }

    @Transactional
    public void aftersaleOutbound(
            String aftersaleNo,
            long villageId,
            long productId,
            int quantity,
            long operatorUserId,
            String remark
    ) {
        if (quantity <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "售后退货数量不合法");
        }
        InventoryStock before = mapper.selectForUpdate(productId);
        if (before == null || before.getVillageId() != villageId) {
            throw new BusinessException(ErrorCode.CONFLICT, "售后出库库存不存在");
        }
        int beforeQuantity = before.getAvailableQuantity();
        if (mapper.deductAvailable(productId, villageId, quantity) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "库存不足，无法执行售后出库");
        }
        InventoryStock after = mapper.selectForUpdate(productId);
        mapper.insertLedger(
                villageId, productId, "AFTERSALE", aftersaleNo, "AFTERSALE_OUTBOUND",
                -quantity, beforeQuantity, after.getAvailableQuantity(), operatorUserId, remark
        );
    }
    @Transactional
    public void releaseOrder(String orderNo, String reason) {
        for (var reservation : mapper.reservationsForUpdate(orderNo)) {
            if (!"LOCKED".equals(reservation.getStatus())) {
                continue;
            }
            if (mapper.release(reservation.getProductId(), reservation.getQuantity()) != 1) {
                throw new BusinessException(ErrorCode.CONFLICT, "库存释放失败");
            }
            mapper.transitionReservation(reservation.getId(), "LOCKED", "RELEASED");
            InventoryStock after = mapper.selectForUpdate(reservation.getProductId());
            mapper.insertLedger(
                    reservation.getVillageId(), reservation.getProductId(), "ORDER", orderNo,
                    "RELEASE", reservation.getQuantity(),
                    after.getAvailableQuantity() - reservation.getQuantity(),
                    after.getAvailableQuantity(), null, reason
            );
        }
    }

    @Transactional
    public void restoreSoldOrder(String orderNo, long operatorUserId, String reason) {
        for (var reservation : mapper.reservationsForUpdate(orderNo)) {
            if (!"CONFIRMED".equals(reservation.getStatus())) {
                continue;
            }
            if (mapper.restoreSold(reservation.getProductId(), reservation.getQuantity()) != 1) {
                throw new BusinessException(ErrorCode.CONFLICT, "已支付订单库存恢复失败");
            }
            mapper.transitionReservation(reservation.getId(), "CONFIRMED", "RELEASED");
            InventoryStock after = mapper.selectForUpdate(reservation.getProductId());
            mapper.insertLedger(
                    reservation.getVillageId(),
                    reservation.getProductId(),
                    "ORDER",
                    orderNo,
                    "CANCEL_RESTORE",
                    reservation.getQuantity(),
                    after.getAvailableQuantity() - reservation.getQuantity(),
                    after.getAvailableQuantity(),
                    operatorUserId,
                    reason
            );
        }
    }
}


