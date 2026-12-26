package com.yunshangdongshi.system.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "app.notification.provider",
        havingValue = "disabled",
        matchIfMissing = true
)
public class DisabledSubscriptionMessageGateway
        implements SubscriptionMessageGateway {
    @Override
    public String provider() {
        return "disabled";
    }

    @Override
    public boolean productionEnabled() {
        return false;
    }

    @Override
    public DeliveryResult send(DeliveryRequest request) {
        throw new SubscriptionDeliveryException(
                false,
                "CHANNEL_DISABLED",
                "微信订阅消息渠道未启用；生产模板和凭据继续受 GAP-015 约束"
        );
    }
}
