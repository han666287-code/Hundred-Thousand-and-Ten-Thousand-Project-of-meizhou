package com.yunshangdongshi.order.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.infrastructure.transaction.TransactionRetryExecutor;
import com.yunshangdongshi.inventory.application.InventoryService;
import com.yunshangdongshi.order.domain.CartItemView;
import com.yunshangdongshi.order.domain.FreightQuote;
import com.yunshangdongshi.order.domain.FreightQuoteStatus;
import com.yunshangdongshi.order.domain.FreightQuoteView;
import com.yunshangdongshi.order.domain.OrderItemRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.order.domain.OrderStatusHistoryRecord;
import com.yunshangdongshi.order.persistence.OrderCancellationMapper;
import com.yunshangdongshi.order.persistence.OrderMapper;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.product.application.ProductService;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.system.application.ShareService;
import com.yunshangdongshi.system.application.UserMessageService;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderMapper orderMapper;
    private final OrderCancellationMapper cancellationMapper;
    private final CartService cartService;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final FreightPolicy freightPolicy;
    private final CommissionPolicy commissionPolicy;
    private final OrderContactResolver contactResolver;
    private final PermissionService permissionService;
    private final TransactionRetryExecutor transactionRetryExecutor;
    private final UserMessageService userMessageService;
    private final ShareService shareService;

    public OrderService(
            OrderMapper orderMapper,
            OrderCancellationMapper cancellationMapper,
            CartService cartService,
            ProductService productService,
            InventoryService inventoryService,
            FreightPolicy freightPolicy,
            CommissionPolicy commissionPolicy,
            OrderContactResolver contactResolver,
            PermissionService permissionService,
            TransactionRetryExecutor transactionRetryExecutor,
            UserMessageService userMessageService,
            ShareService shareService
    ) {
        this.orderMapper = orderMapper;
        this.cancellationMapper = cancellationMapper;
        this.cartService = cartService;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.freightPolicy = freightPolicy;
        this.commissionPolicy = commissionPolicy;
        this.contactResolver = contactResolver;
        this.permissionService = permissionService;
        this.transactionRetryExecutor = transactionRetryExecutor;
        this.userMessageService = userMessageService;
        this.shareService = shareService;
    }

    public FreightQuoteView quoteFreight(
            long userId,
            long villageId,
            Long addressId,
            OrderContact contact
    ) {
        CheckoutSummary checkout = checkoutSummary(userId, villageId);
        OrderContactResolver.ResolvedContact resolvedContact =
                contactResolver.resolve(userId, addressId, contact);
        FreightQuote quote = freightPolicy.quote(
                villageId,
                checkout.totalAmount(),
                contactResolver.deliveryRegion(resolvedContact.contact())
        );
        BigDecimal orderAmount = quote.chargeable()
                ? checkout.totalAmount().add(quote.freightAmount())
                : null;
        return new FreightQuoteView(
                villageId,
                resolvedContact.addressId(),
                "EXPRESS",
                checkout.totalAmount(),
                quote.freightAmount(),
                orderAmount,
                quote.status(),
                quote.ruleVersion(),
                quote.reason()
        );
    }

    public OrderRecord create(
            long userId,
            long villageId,
            String idempotencyKey,
            Long addressId,
            OrderContact contact,
            String buyerRemark
    ) {
        return create(
                userId,
                villageId,
                idempotencyKey,
                addressId,
                contact,
                buyerRemark,
                null
        );
    }

    public OrderRecord create(
            long userId,
            long villageId,
            String idempotencyKey,
            Long addressId,
            OrderContact contact,
            String buyerRemark,
            String shareCode
    ) {
        try {
            return transactionRetryExecutor.execute(() -> createInTransaction(
                    userId,
                    villageId,
                    idempotencyKey,
                    addressId,
                    contact,
                    buyerRemark,
                    shareCode
            ));
        } catch (PessimisticLockingFailureException exception) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单并发处理冲突，请稍后重试");
        }
    }

    private OrderRecord createInTransaction(
            long userId,
            long villageId,
            String idempotencyKey,
            Long addressId,
            OrderContact contact,
            String buyerRemark,
            String shareCode
    ) {
        OrderRecord existing = orderMapper.selectByIdempotency(userId, idempotencyKey);
        if (existing != null) {
            return existing;
        }
        CheckoutSummary checkout = checkoutSummary(userId, villageId);
        OrderContactResolver.ResolvedContact resolvedContact =
                contactResolver.resolve(userId, addressId, contact);
        FreightQuote quote = requireChargeableQuote(villageId, checkout, resolvedContact.contact());
        BigDecimal total = checkout.totalAmount();
        OrderRecord order = new OrderRecord();
        order.setOrderNo("ORD-" + UUID.randomUUID());
        order.setUserId(userId);
        order.setVillageId(villageId);
        order.setTotalAmount(total);
        order.setFreightAmount(quote.freightAmount());
        order.setFreightRuleVersion(quote.ruleVersion());
        CommissionPolicy.CommissionSnapshot commission =
                commissionPolicy.resolve(villageId);
        if (commission != null) {
            order.setCommissionRuleVersionId(commission.ruleVersionId());
            order.setCommissionRate(commission.rate());
        }
        order.setPayAmount(total.add(quote.freightAmount()));
        OrderContact deliveryContact = resolvedContact.contact();
        order.setReceiverName(deliveryContact.receiverName());
        order.setReceiverMobile(deliveryContact.receiverMobile());
        order.setReceiverProvince(deliveryContact.province());
        order.setReceiverCity(deliveryContact.city());
        order.setReceiverDistrict(deliveryContact.district());
        order.setReceiverAddress(deliveryContact.fullAddress());
        order.setBuyerRemark(buyerRemark);
        order.setIdempotencyKey(idempotencyKey);
        order.setOrderStatus("PENDING_PAYMENT");
        order.setPaymentStatus("UNPAID");
        order.setDeliveryStatus("NOT_SHIPPED");
        order.setPaidAmount(BigDecimal.ZERO);
        order.setRefundedAmount(BigDecimal.ZERO);
        orderMapper.insert(order);

        LocalDateTime expiresAt = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(15);
        for (CheckoutLine line : checkout.lines()) {
            orderMapper.insertItem(new OrderItemRecord(
                    null, order.getId(), line.product().getId(), line.product().getName(),
                    line.product().getSalePrice(), line.quantity(), line.subtotal()
            ));
            inventoryService.reserve(
                    order.getOrderNo(),
                    villageId,
                    line.product().getId(),
                    line.quantity(),
                    expiresAt
            );
        }
        orderMapper.history(
                order.getId(), null, "PENDING_PAYMENT",
                "CREATE", order.getOrderNo(), userId, null
        );
        cartService.clearSelected(userId, villageId);
        shareService.attributeOrder(
                new ShareService.OrderAttributionCommand(
                        order.getOrderNo(),
                        userId,
                        villageId,
                        shareCode,
                        checkout.lines().stream()
                                .map(line -> line.product().getId())
                                .toList()
                )
        );
        userMessageService.createBusinessMessage(
                new UserMessageService.BusinessMessageCommand(
                        userId,
                        "ORDER",
                        order.getOrderNo(),
                        "订单已创建",
                        "订单 " + order.getOrderNo()
                                + " 已创建，应付金额 "
                                + order.getPayAmount().toPlainString()
                                + " 元，请在有效期内完成支付。",
                        "/pages/orders/index",
                        false,
                        null,
                        null
                )
        );
        return order;
    }

    private CheckoutSummary checkoutSummary(long userId, long villageId) {
        List<CartItemView> cartItems = cartService.selectedForCheckout(userId, villageId);
        if (cartItems.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "没有选中可结算商品");
        }
        List<CheckoutLine> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CartItemView item : cartItems) {
            if (!item.isValid()) {
                throw new BusinessException(
                        ErrorCode.CONFLICT, "购物车商品已失效：" + item.getInvalidReason()
                );
            }
            ProductRecord product = productService.getForOrder(item.getProductId());
            if (!"ON_SALE".equals(product.getStatus()) || product.getVillageId() != villageId) {
                throw new BusinessException(ErrorCode.CONFLICT, "购物车商品已失效");
            }
            BigDecimal subtotal = product.getSalePrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()));
            total = total.add(subtotal);
            lines.add(new CheckoutLine(product, item.getQuantity(), subtotal));
        }
        return new CheckoutSummary(List.copyOf(lines), total);
    }

    private FreightQuote requireChargeableQuote(
            long villageId,
            CheckoutSummary checkout,
            OrderContact contact
    ) {
        FreightQuote quote = freightPolicy.quote(
                villageId,
                checkout.totalAmount(),
                contactResolver.deliveryRegion(contact)
        );
        if (quote.status() == FreightQuoteStatus.UNCONFIGURED) {
            throw new BusinessException(ErrorCode.CONFLICT, quote.reason());
        }
        if (quote.status() == FreightQuoteStatus.NOT_DELIVERABLE) {
            throw new BusinessException(ErrorCode.CONFLICT, quote.reason());
        }
        if (!quote.chargeable()) {
            throw new BusinessException(ErrorCode.CONFLICT, "运费报价状态异常");
        }
        return quote;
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

    public List<OrderStatusHistoryRecord> listHistoryForUser(long userId, String orderNo) {
        OrderRecord order = getForUser(userId, orderNo);
        return orderMapper.selectHistory(order.getId());
    }

    public List<OrderStatusHistoryRecord> listHistoryForAdmin(long operatorUserId, String orderNo) {
        OrderRecord order = getForAdmin(operatorUserId, orderNo);
        return orderMapper.selectHistory(order.getId());
    }

    public void recordHistory(
            long orderId,
            String fromStatus,
            String toStatus,
            String eventType,
            String businessNo,
            Long operatorUserId,
            String reason
    ) {
        orderMapper.history(
                orderId, fromStatus, toStatus, eventType,
                businessNo, operatorUserId, reason
        );
    }

    public OrderRecord get(String orderNo) {
        OrderRecord order = orderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return order;
    }

    public OrderRecord getForUpdate(String orderNo) {
        OrderRecord order = orderMapper.selectByOrderNoForUpdate(orderNo);
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return order;
    }

    public OrderRecord getForUserForUpdate(long userId, String orderNo) {
        OrderRecord order = getForUpdate(orderNo);
        if (order.getUserId() == null || order.getUserId() != userId) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return order;
    }

    public List<OrderRecord> listUser(long userId, int limit) {
        return orderMapper.selectUserOrders(userId, Math.min(Math.max(limit, 1), 100));
    }

    @Transactional
    public boolean markPaid(String orderNo, BigDecimal amount) {
        OrderRecord order = get(orderNo);
        if (orderMapper.markPaid(orderNo, amount) == 1) {
            inventoryService.confirmOrder(orderNo);
            orderMapper.history(
                    order.getId(), order.getOrderStatus(), "PAID",
                    "PAYMENT_SUCCESS", orderNo, null, null
            );
            return true;
        }
        OrderRecord current = get(orderNo);
        if ("CANCELLED".equals(current.getOrderStatus())
                && "UNPAID".equals(current.getPaymentStatus())) {
            return false;
        }
        return !"UNPAID".equals(current.getPaymentStatus());
    }

    @Transactional
    public void markShipped(String orderNo) {
        OrderRecord order = get(orderNo);
        if (cancellationMapper.countPending(orderNo) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单存在待处理取消申请，暂不可发货");
        }
        if (orderMapper.markShipped(orderNo) == 1) {
            orderMapper.history(
                    order.getId(), order.getDeliveryStatus(), "SHIPPED",
                    "PACKAGE_CREATED", orderNo, null, null
            );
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
        orderMapper.history(
                order.getId(), order.getOrderStatus(), "COMPLETED",
                "CONFIRM_RECEIPT", orderNo, userId, null
        );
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
            orderMapper.history(
                    order.getId(), "PENDING_PAYMENT", "CANCELLED",
                    "CANCEL", orderNo, null, reason
            );
        }
    }

    @Transactional
    public void cancelPaidAfterRefund(String orderNo, long operatorUserId, String reason) {
        OrderRecord order = getForUpdate(orderNo);
        if (orderMapper.markCancelledAfterPaid(orderNo) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单退款后状态不满足取消条件");
        }
        inventoryService.restoreSoldOrder(orderNo, operatorUserId, reason);
        orderMapper.history(
                order.getId(), "PAID", "CANCELLED",
                "PAID_CANCEL", orderNo, operatorUserId, reason
        );
    }

    @Transactional
    public void addRefundedAmount(String orderNo, BigDecimal amount) {
        if (orderMapper.addRefunded(orderNo, amount) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单退款状态更新失败");
        }
    }

    private record CheckoutLine(
            ProductRecord product,
            int quantity,
            BigDecimal subtotal
    ) {
    }

    private record CheckoutSummary(
            List<CheckoutLine> lines,
            BigDecimal totalAmount
    ) {
    }

}



