package com.yunshangdongshi.finance.application;

import com.yunshangdongshi.finance.domain.CommissionRuleVersionRecord;
import com.yunshangdongshi.finance.persistence.CommissionRuleMapper;
import com.yunshangdongshi.order.application.CommissionPolicy;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Component
public class ConfiguredCommissionPolicy implements CommissionPolicy {
    private final CommissionRuleMapper mapper;

    public ConfiguredCommissionPolicy(CommissionRuleMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public CommissionSnapshot resolve(long villageId) {
        CommissionRuleVersionRecord version = mapper.selectActiveVersionForVillage(
                villageId, LocalDateTime.now(ZoneOffset.UTC)
        );
        if (version == null) {
            return null;
        }
        return new CommissionSnapshot(version.id(), version.rate());
    }
}
