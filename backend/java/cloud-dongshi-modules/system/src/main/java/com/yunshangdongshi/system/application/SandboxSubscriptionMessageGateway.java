package com.yunshangdongshi.system.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        name = "app.notification.provider",
        havingValue = "sandbox"
)
public class SandboxSubscriptionMessageGateway
        implements SubscriptionMessageGateway {
    @Override
    public String provider() {
        return "sandbox";
    }

    @Override
    public boolean productionEnabled() {
        return false;
    }

    @Override
    public DeliveryResult send(DeliveryRequest request) {
        if (request.templateCode().contains("TEST_FAILURE")) {
            throw new SubscriptionDeliveryException(
                    true,
                    "SANDBOX_TEMPLATE_FAILURE",
                    "Sandbox 模板模拟可重试失败"
            );
        }
        return new DeliveryResult(
                "SBX-" + UUID.randomUUID(),
                LocalDateTime.now(ZoneOffset.UTC)
        );
    }
}
