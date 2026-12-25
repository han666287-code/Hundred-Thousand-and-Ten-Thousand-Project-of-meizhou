package com.yunshangdongshi.payment.domain;

import java.time.LocalDateTime;

public record PaymentMerchantRecord(
        Long id,
        String merchantConfigNo,
        String channel,
        String providerMode,
        String serviceProviderId,
        String merchantId,
        String subMerchantId,
        String appId,
        String legalEntityName,
        String scopeType,
        Long scopeId,
        String credentialRef,
        String credentialVersion,
        String status,
        LocalDateTime effectiveFrom,
        LocalDateTime effectiveTo,
        int version,
        Long createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
