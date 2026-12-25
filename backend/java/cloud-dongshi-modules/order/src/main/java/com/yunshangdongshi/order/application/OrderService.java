package com.yunshangdongshi.order.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.infrastructure.transaction.TransactionRetryExecutor;
import com.yunshangdongshi.inventory.application.InventoryService;
import com.yunshangdongshi.order.domain.CartItemView;
import com.yunshangdongshi.order.domain.OrderItemRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.order.persistence.OrderMapper;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.product.application.ProductService;
import com.yunshangdongshi.product.domain.ProductRecord;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderMapper orderMapper;
    private final CartService cartService;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final FreightPolicy freightPolicy;
    private final PermissionService permissionService;
    private final TransactionRetryExecutor transactionRetryExecutor;

    public OrderService(
            OrderMapper orderMapper,
            CartService cartService,
            ProductService productService,
            InventoryService inventoryService,
            FreightPolicy freightPolicy,
            PermissionService permissionService,
            TransactionRetryExecutor transactionRetryExecutor
    ) {
        this.orderMapper = orderMapper;
        this.cartService = cartService;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.freightPolicy = freightPolicy;
        this.permissionService = permissionService;
        this.transactionRetryExecutor = transactionRetryExecutor;
    }

    public OrderRecord create(
            long userId,
            long villageId,
            String idempotencyKey,
            String receiverName,
            String receiverMobile,
            String receiverAddress,
            String buyerRemark
    ) {
        try {
            return transactionRetryExecutor.execute(() -> createInTransaction(
                    userId, villageId, idempotencyKey,
                    receiverName, receiverMobile, receiverAddress, buyerRemark
            ));
        } catch (PessimisticLockingFailureException exception) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单并发处理冲突，请稍后重试");
        }
    }

    private OrderRecord createInTransaction(
            long userId,
            long villageId,
            String idempotencyKey,
            String receiverName,
            String receiverMobile,
            String receiverAddress,
            String buyerRemark
    ) {
        OrderRecord existing = orderMapper.selectByIdempotency(userId, idempotencyKey);
        if (existing != null) {
            return existing;
        }
        List<CartItemView> cartItems = cartService.selectedForCheckout(userId, villageId);
        if (cartItems.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "没有选中可结算商品");
        }
        for (CartItemView item : cartItems) {
            if (!item.isValid()) {
                throw new BusinessException(
                        ErrorCode.CONFLICT, "购物车商品已失效：" + item.getInvalidReason()
                );
            }
        }
        BigDecimal total = BigDecimal.ZERO;
        for (CartItemView item : cartItems) {
            ProductRecord product = productService.getForOrder(item.getProductId());
            if (!"ON_SALE".equals(product.getStatus()) || product.getVillageId() != villageId) {
                throw new BusinessException(ErrorCode.CONFLICT, "购物车商品已失效");
            }
            total = total.add(product.getSalePrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        BigDecimal freight = freightPolicy.calculate(villageId, total);
        OrderRecord order = new OrderRecord();
        order.setOrderNo("ORD-" + UUID.randomUUID());
        order.setUserId(userId);
        order.setVillageId(villageId);
        order.setTotalAmount(total);
        order.setFreightAmount(freight);
        order.setPayAmount(total.add(freight));
        order.setReceiverName(receiverName);
        order.setReceiverMobile(receiverMobile);
        order.setReceiverAddress(receiverAddress);
        order.setBuyerRemark(buyerRemark);
        order.setIdempotencyKey(idempotencyKey);
        order.setOrderStatus("PENDING_PAYMENT");
        order.setPaymentStatus("UNPAID");
        order.setDeliveryStatus("NOT_SHIPPED");
        order.setPaidAmount(BigDecimal.ZERO);
        order.setRefundedAmount(BigDecimal.ZERO);
        orderMapper.insert(order);

        LocalDateTime expiresAt = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(15);
        for (CartItemView item : cartItems) {
            ProductRecord product = productService.getForOrder(item.getProductId());
            BigDecimal subtotal = product.getSalePrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            orderMapper.insertItem(new OrderItemRecord(
                    null, order.getId(), item.getProductId(), product.getName(),
                    product.getSalePrice(), item.getQuantity(), subtotal
            ));
            inventoryService.reserve(order.getOrderNo(), villageId, item.getProductId(), item.getQuantity(), expiresAt);
        }
        orderMapper.history(order.getId(), "PENDING_PAYMENT", "CREATE", order.getOrderNo(), userId, null);
        cartService.clearSelected(userId, villageId);
        return order;
    }

    public OrderRecord getForUser(long userId, String orderNo) {
        OrderRecord order = get(orderNo);
        if (order.getUserId() == null || order.getUserId() != userId) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return order;
    }

    public OrderRecord getForAdmin(long operatorUserId, String orderNo) {
        OrderRecord order = get(orderNo);
        permissionService.requireAccess(operatorUserId, "order:read", null, order.getVillageId(), null);
        return order;
    }
    public OrderItemRecord getItem(String orderNo, long orderItemId) {
        OrderRecord order = get(orderNo);
        OrderItemRecord item = orderMapper.selectItem(order.getId(), orderItemId);
        if (item == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "订单明细不属于当前订单");
        }
        return item;
    }

    public List<OrderItemRecord> listItemsForUser(long userId, String orderNo) {
        OrderRecord order = getForUser(userId, orderNo);
        return orderMapper.selectItems(order.getId());
    }
    public OrderRecord get(String orderNo) {
        OrderRecord order = orderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return order;
    }

    public List<OrderRecord> listUser(long userId, int limit) {
        return orderMapper.selectUserOrders(userId, Math.min(Math.max(limit, 1), 100));
    }

    @Transactional
    public void markPaid(String orderNo, BigDecimal amount) {
        OrderRecord order = get(orderNo);
        if (orderMapper.markPaid(orderNo, amount) == 1) {
            inventoryService.confirmOrder(orderNo);
            orderMapper.history(order.getId(), "PAID", "PAYMENT_SUCCESS", orderNo, null, null);
        }
    }

    @Transactional
    public void markShipped(String orderNo) {
        OrderRecord order = get(orderNo);
        if (orderMapper.markShipped(orderNo) == 1) {
            orderMapper.history(order.getId(), order.getOrderStatus(), "PACKAGE_CREATED", orderNo, null, null);
        }
    }

    @Transactional
    public void confirmReceipt(long userId, String orderNo) {
        OrderRecord order = getForUser(userId, orderNo);
        if ("DELIVERED".equals(order.getDeliveryStatus())) {
            return;
        }
        if (orderMapper.markDelivered(orderNo) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单当前状态不可确认收货");
        }
        orderMapper.history(order.getId(), "COMPLETED", "CONFIRM_RECEIPT", orderNo, userId, null);
    }
    @Transactional
    public void cancelForUser(long userId, String orderNo, String reason) {
        getForUser(userId, orderNo);
        cancel(orderNo, reason);
    }

    @Transactional
    public void cancel(String orderNo, String reason) {
        OrderRecord order = get(orderNo);
        if (orderMapper.markCancelled(orderNo) == 1) {
            inventoryService.releaseOrder(orderNo, reason);
            orderMapper.history(order.getId(), "CANCELLED", "CANCEL", orderNo, null, reason);
        }
    }

    @Transactional
    public void addRefundedAmount(String orderNo, BigDecimal amount) {
        if (orderMapper.addRefunded(orderNo, amount) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单退款状态更新失败");
        }
    }
}



