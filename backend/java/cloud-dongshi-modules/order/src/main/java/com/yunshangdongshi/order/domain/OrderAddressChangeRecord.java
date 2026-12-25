package com.yunshangdongshi.order.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;

public record OrderAddressChangeRecord(
        Long id,
        String changeNo,
        String orderNo,
        Long villageId,
        Long operatorUserId,
        String previousReceiverName,
        @JsonIgnore String previousReceiverMobile,
        String previousProvince,
        String previousCity,
        String previousDistrict,
        String previousAddress,
        String newReceiverName,
        @JsonIgnore String newReceiverMobile,
        String newProvince,
        String newCity,
        String newDistrict,
        String newAddress,
        String reason,
        LocalDateTime createdAt
) {
}
