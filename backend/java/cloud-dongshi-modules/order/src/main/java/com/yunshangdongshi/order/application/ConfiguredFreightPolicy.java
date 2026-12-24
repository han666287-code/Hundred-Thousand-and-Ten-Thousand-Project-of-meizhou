package com.yunshangdongshi.order.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.system.persistence.ConfigMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class ConfiguredFreightPolicy implements FreightPolicy {
    private final ConfigMapper configMapper;

    public ConfiguredFreightPolicy(ConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    @Override
    public BigDecimal calculate(long villageId, BigDecimal goodsAmount) {
        return configMapper.select("PLATFORM", null).stream()
                .filter(config -> "freight.flat_amount".equals(config.configKey()))
                .findFirst()
                .map(config -> new BigDecimal(config.configValue()))
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.CONFLICT, "运费规则尚未配置，不能创建收费订单"
                ));
    }
}
