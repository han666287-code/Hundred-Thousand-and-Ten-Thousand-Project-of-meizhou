package com.yunshangdongshi.system.application;

import java.time.LocalDateTime;

public interface SubscriptionMessageGateway {
    String provider();

    boolean productionEnabled();

    DeliveryResult send(DeliveryRequest request);

    record DeliveryRequest(
            long userId,
            String templateCode,
            String pagePath,
            String businessType,
            String businessNo,
            String messageTitle
    ) {
    }

    record DeliveryResult(
            String providerMessageNo,
            LocalDateTime sentAt
    ) {
    }
}
