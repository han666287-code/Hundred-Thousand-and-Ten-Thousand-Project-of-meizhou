package com.yunshangdongshi.order.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.order.domain.FreightQuote;
import com.yunshangdongshi.order.domain.FreightQuoteStatus;
import com.yunshangdongshi.order.domain.OrderAddressChangeRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.order.persistence.OrderAddressChangeMapper;
import com.yunshangdongshi.order.persistence.OrderMapper;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.village.application.VillageOperationalAccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class OrderAddressService {
    private final OrderAddressChangeMapper changeMapper;
    private final OrderMapper orderMapper;
    private final OrderService orderService;
    private final OrderContactResolver contactResolver;
    private final FreightPolicy freightPolicy;
    private final PermissionService permissionService;
    private final VillageOperationalAccessService operationalAccess;

    public OrderAddressService(
            OrderAddressChangeMapper changeMapper,
            OrderMapper orderMapper,
            OrderService orderService,
            OrderContactResolver contactResolver,
            FreightPolicy freightPolicy,
            PermissionService permissionService,
            VillageOperationalAccessService operationalAccess
    ) {
        this.changeMapper = changeMapper;
        this.orderMapper = orderMapper;
        this.orderService = orderService;
        this.contactResolver = contactResolver;
        this.freightPolicy = freightPolicy;
        this.permissionService = permissionService;
        this.operationalAccess = operationalAccess;
    }

    @Transactional
    public OrderAddressChangeRecord changeAddress(
            long operatorUserId,
            String orderNo,
            Long addressId,
            OrderContact contact,
            String reason
    ) {
        OrderRecord order = orderService.getForUpdate(orderNo);
        operationalAccess.requireOperate(
                operatorUserId, "order:manage", order.getVillageId()
        );
        if (!"PAID".equals(order.getOrderStatus())
                || !"PAID".equals(order.getPaymentStatus())
                || !"NOT_SHIPPED".equals(order.getDeliveryStatus())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "仅已支付且未发货订单可由村级负责人协助修改收货地址"
            );
        }
        String normalizedReason = requiredText(reason, "变更原因", 500);
        OrderContactResolver.ResolvedContact resolved =
                contactResolver.resolve(order.getUserId(), addressId, contact);
        OrderContact newContact = resolved.contact();
        FreightQuote currentQuote = freightPolicy.quote(
                order.getVillageId(),
                order.getTotalAmount(),
                contactResolver.deliveryRegion(newContact)
        );
        if (currentQuote.status() != FreightQuoteStatus.CONFIGURED
                || currentQuote.freightAmount() == null) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, currentQuote.reason() == null
                    ? "当前配送规则不可用，暂不能修改地址" : currentQuote.reason()
            );
        }
        if (currentQuote.freightAmount().compareTo(order.getFreightAmount()) != 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "新地址运费发生变化，当前不支持自动调整"
            );
        }

        String newAddress = newContact.fullAddress();
        if (orderMapper.updateShippingAddress(
                orderNo,
                newContact.receiverName(),
                newContact.receiverMobile(),
                newContact.province(),
                newContact.city(),
                newContact.district(),
                newAddress
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单地址状态已变化，请刷新后重试");
        }
        String changeNo = "OAC-" + UUID.randomUUID();
        changeMapper.insert(
                changeNo,
                orderNo,
                order.getVillageId(),
                operatorUserId,
                order.getReceiverName(),
                order.getReceiverMobile(),
                order.getReceiverProvince(),
                order.getReceiverCity(),
                order.getReceiverDistrict(),
                order.getReceiverAddress(),
                newContact.receiverName(),
                newContact.receiverMobile(),
                newContact.province(),
                newContact.city(),
                newContact.district(),
                newAddress,
                normalizedReason
        );
        orderService.recordHistory(
                order.getId(), order.getOrderStatus(), order.getOrderStatus(),
                "ADDRESS_CHANGED", changeNo, operatorUserId, normalizedReason
        );
        return changeMapper.selectByChangeNo(changeNo);
    }

    public List<OrderAddressChangeRecord> listForAdmin(long operatorUserId, String orderNo) {
        OrderRecord order = orderService.get(orderNo);
        permissionService.requireAccess(
                operatorUserId, "order:manage", null, order.getVillageId(), null
        );
        return changeMapper.listByOrderNo(orderNo);
    }

    public List<OrderAddressChangeRecord> listForUser(long userId, String orderNo) {
        orderService.getForUser(userId, orderNo);
        return changeMapper.listByOrderNo(orderNo);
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
}
