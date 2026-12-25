package com.yunshangdongshi.order.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.IdentityProfileService;
import com.yunshangdongshi.order.domain.DeliveryRegion;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class OrderContactResolver {
    private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");

    private final IdentityProfileService identityProfileService;

    public OrderContactResolver(IdentityProfileService identityProfileService) {
        this.identityProfileService = identityProfileService;
    }

    public ResolvedContact resolve(long userId, Long addressId, OrderContact contact) {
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

    public DeliveryRegion deliveryRegion(OrderContact contact) {
        return new DeliveryRegion(contact.province(), contact.city(), contact.district());
    }

    public String requiredText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "过长");
        }
        return normalized;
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

    public record ResolvedContact(
            Long addressId,
            OrderContact contact
    ) {
    }
}
