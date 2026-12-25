package com.yunshangdongshi.order.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.IdentityProfileService;
import com.yunshangdongshi.infrastructure.transaction.TransactionRetryExecutor;
import com.yunshangdongshi.inventory.application.InventoryService;
import com.yunshangdongshi.order.domain.CartItemView;
import com.yunshangdongshi.order.domain.DeliveryRegion;
import com.yunshangdongshi.order.domain.FreightQuote;
import com.yunshangdongshi.order.domain.FreightQuoteStatus;
import com.yunshangdongshi.order.domain.FreightQuoteView;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class OrderService {
    private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");

    private final OrderMapper orderMapper;
    private final CartService cartService;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final FreightPolicy freightPolicy;
    private final IdentityProfileService identityProfileService;
    private final PermissionService permissionService;
    private final TransactionRetryExecutor transactionRetryExecutor;

    public OrderService(
            OrderMapper orderMapper,
            CartService cartService,
            ProductService productService,
            InventoryService inventoryService,
            FreightPolicy freightPolicy,
            IdentityProfileService identityProfileService,
            PermissionService permissionService,
            TransactionRetryExecutor transactionRetryExecutor
    ) {
        this.orderMapper = orderMapper;
        this.cartService = cartService;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.freightPolicy = freightPolicy;
        this.identityProfileService = identityProfileService;
        this.permissionService = permissionService;
        this.transactionRetryExecutor = transactionRetryExecutor;
    }

    public FreightQuoteView quoteFreight(
            long userId,
            long villageId,
            Long addressId,
            OrderContact contact
    ) {
        CheckoutSummary checkout = checkoutSummary(userId, villageId);
        ResolvedContact resolvedContact = resolveContact(userId, addressId, contact);
        FreightQuote quote = freightPolicy.quote(
                villageId,
                checkout.totalAmount(),
                deliveryRegion(resolvedContact.contact())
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
        try {
            return transactionRetryExecutor.execute(() -> createInTransaction(
                    userId, villageId, idempotencyKey, addressId, contact, buyerRemark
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
            String buyerRemark
    ) {
        OrderRecord existing = orderMapper.selectByIdempotency(userId, idempotencyKey);
        if (existing != null) {
            return existing;
        }
        CheckoutSummary checkout = checkoutSummary(userId, villageId);
        ResolvedContact resolvedContact = resolveContact(userId, addressId, contact);
        FreightQuote quote = requireChargeableQuote(villageId, checkout, resolvedContact.contact());
        BigDecimal total = checkout.totalAmount();
        OrderRecord order = new OrderRecord();
        order.setOrderNo("ORD-" + UUID.randomUUID());
        order.setUserId(userId);
        order.setVillageId(villageId);
        order.setTotalAmount(total);
        order.setFreightAmount(quote.freightAmount());
        order.setFreightRuleVersion(quote.ruleVersion());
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
        orderMapper.history(order.getId(), "PENDING_PAYMENT", "CREATE", order.getOrderNo(), userId, null);
        cartService.clearSelected(userId, villageId);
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
                deliveryRegion(contact)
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

    private ResolvedContact resolveContact(
            long userId,
            Long addressId,
            OrderContact contact
    ) {
        if (addressId != null) {
            IdentityProfileService.AddressSnapshot address =
                    identityProfileService.addressSnapshot(userId, addressId);
            return new ResolvedContact(
                    address.id(),
                    validatedContact(
                            address.receiverName(),
                            address.receiverMobile(),
                            address.province(),
                            address.city(),
                            address.district(),
                            address.detailAddress()
                    )
            );
        }
        if (contact == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择收货地址或填写完整收货信息");
        }
        return new ResolvedContact(null, validatedContact(
                contact.receiverName(),
                contact.receiverMobile(),
                contact.province(),
                contact.city(),
                contact.district(),
                contact.detailAddress()
        ));
    }

    private OrderContact validatedContact(
            String receiverName,
            String receiverMobile,
            String province,
            String city,
            String district,
            String detailAddress
    ) {
        String normalizedName = requiredText(receiverName, "收货人", 100);
        String normalizedMobile = requiredText(receiverMobile, "收货手机号", 11);
        if (!MOBILE.matcher(normalizedMobile).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "收货手机号格式不正确");
        }
        return new OrderContact(
                normalizedName,
                normalizedMobile,
                requiredText(province, "收货省份", 50),
                requiredText(city, "收货城市", 50),
                requiredText(district, "收货区县", 50),
                requiredText(detailAddress, "详细地址", 500)
        );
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

    private DeliveryRegion deliveryRegion(OrderContact contact) {
        return new DeliveryRegion(contact.province(), contact.city(), contact.district());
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

    private record ResolvedContact(
            Long addressId,
            OrderContact contact
    ) {
    }
}



