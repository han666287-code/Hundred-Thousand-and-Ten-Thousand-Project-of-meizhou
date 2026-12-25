package com.yunshangdongshi.order.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.order.domain.DeliveryRegion;
import com.yunshangdongshi.order.domain.FreightQuote;
import com.yunshangdongshi.order.domain.FreightQuoteStatus;
import com.yunshangdongshi.system.domain.ConfigRecord;
import com.yunshangdongshi.system.persistence.ConfigMapper;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ConfiguredFreightPolicy implements FreightPolicy {
    private static final String FLAT_AMOUNT_KEY = "freight.flat_amount";
    private static final String DELIVERY_SCOPE_KEY = "freight.delivery_scope";

    private final ConfigMapper configMapper;
    private final ObjectMapper objectMapper;

    public ConfiguredFreightPolicy(ConfigMapper configMapper, ObjectMapper objectMapper) {
        this.configMapper = configMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public FreightQuote quote(
            long villageId,
            BigDecimal goodsAmount,
            DeliveryRegion deliveryRegion
    ) {
        Map<String, ConfigRecord> configs = configMapper.select("PLATFORM", null).stream()
                .collect(Collectors.toMap(
                        ConfigRecord::configKey,
                        Function.identity(),
                        (first, ignored) -> first
                ));
        ConfigRecord amountConfig = configs.get(FLAT_AMOUNT_KEY);
        ConfigRecord scopeConfig = configs.get(DELIVERY_SCOPE_KEY);
        BigDecimal flatAmount = parseAmount(amountConfig);
        List<DeliveryRegion> deliveryScope = parseScope(scopeConfig);

        if (flatAmount == null && deliveryScope == null) {
            return unconfigured("运费规则尚未配置，不能生成收费金额");
        }
        if (flatAmount == null) {
            return unconfigured("运费金额尚未配置，不能生成收费金额");
        }
        if (deliveryScope == null) {
            return unconfigured("配送范围尚未配置，不能生成收费金额");
        }

        String ruleVersion = "flat_amount@" + amountConfig.version()
                + "|delivery_scope@" + scopeConfig.version();
        if (!deliveryScope.contains(deliveryRegion)) {
            return new FreightQuote(
                    FreightQuoteStatus.NOT_DELIVERABLE,
                    null,
                    ruleVersion,
                    "收货地址不在已配置配送范围内"
            );
        }
        return new FreightQuote(
                FreightQuoteStatus.CONFIGURED,
                flatAmount,
                ruleVersion,
                null
        );
    }

    private BigDecimal parseAmount(ConfigRecord config) {
        if (config == null || blank(config.configValue())) {
            return null;
        }
        if (!"NUMBER".equals(config.configType())) {
            throw invalid("运费金额配置类型必须为 NUMBER");
        }
        try {
            BigDecimal amount = new BigDecimal(config.configValue().trim());
            if (amount.signum() < 0 || amount.stripTrailingZeros().scale() > 2) {
                throw invalid("运费金额必须为非负数且最多保留两位小数");
            }
            return amount;
        } catch (NumberFormatException exception) {
            throw invalid("运费金额配置不合法");
        }
    }

    private List<DeliveryRegion> parseScope(ConfigRecord config) {
        if (config == null || blank(config.configValue())) {
            return null;
        }
        if (!"JSON".equals(config.configType())) {
            throw invalid("配送范围配置类型必须为 JSON");
        }
        try {
            List<DeliveryRegion> scope = objectMapper.readValue(
                    config.configValue(),
                    new TypeReference<List<DeliveryRegion>>() {
                    }
            );
            if (scope == null) {
                throw invalid("配送范围配置不合法");
            }
            for (DeliveryRegion region : scope) {
                if (region == null
                        || blank(region.province())
                        || blank(region.city())
                        || blank(region.district())) {
                    throw invalid("配送范围必须包含完整的省、市、区县");
                }
            }
            return scope.stream()
                    .map(region -> new DeliveryRegion(
                            region.province().trim(),
                            region.city().trim(),
                            region.district().trim()
                    ))
                    .toList();
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw invalid("配送范围配置不合法");
        }
    }

    private FreightQuote unconfigured(String reason) {
        return new FreightQuote(
                FreightQuoteStatus.UNCONFIGURED,
                null,
                null,
                reason
        );
    }

    private BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.CONFLICT, message);
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
