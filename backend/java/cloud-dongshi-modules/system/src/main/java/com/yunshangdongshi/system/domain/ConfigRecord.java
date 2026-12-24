package com.yunshangdongshi.system.domain;

public record ConfigRecord(
        String scopeType,
        Long scopeId,
        String configKey,
        String configType,
        String configValue,
        int version
) {
}
