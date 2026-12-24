package com.yunshangdongshi.order.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.inventory.application.InventoryService;
import com.yunshangdongshi.order.domain.CartItemRecord;
import com.yunshangdongshi.order.domain.OrderItemRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.order.persistence.CartMapper;
import com.yunshangdongshi.order.persistence.OrderMapper;
import com.yunshangdongshi.product.application.ProductService;
import com.yunshangdongshi.product.domain.ProductRecord;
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
    private final CartMapper cartMapper;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final FreightPolicy freightPolicy;

    public OrderService(
            OrderMapper orderMapper,
            CartMapper cartMapper,
            ProductService productService,
            InventoryService inventoryService,
            FreightPolicy freightPolicy
    ) {
        this.orderMapper = orderMapper;
        this.cartMapper = cartMapper;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.freightPolicy = freightPolicy;
    }

    @Transactional
    public OrderRecord create(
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
        List<CartItemRecord> cartItems = cartMapper.selected(userId, villageId);
        if (cartItems.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "没有选中可结算商品");
        }
        BigDecimal total = BigDecimal.ZERO;
        for (CartItemRecord item : cartItems) {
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
        for (CartItemRecord item : cartItems) {
            ProductRecord product = productService.getForOrder(item.getProductId());
            BigDecimal subtotal = product.getSalePrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            orderMapper.insertItem(new OrderItemRecord(
                    null, order.getId(), item.getProductId(), product.getName(),
                    product.getSalePrice(), item.getQuantity(), subtotal
            ));
            inventoryService.reserve(order.getOrderNo(), villageId, item.getProductId(), item.getQuantity(), expiresAt);
        }
        orderMapper.history(order.getId(), "PENDING_PAYMENT", "CREATE", order.getOrderNo(), userId, null);
        cartMapper.clearSelected(userId, villageId);
        return order;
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
