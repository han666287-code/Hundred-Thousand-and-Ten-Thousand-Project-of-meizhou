package com.yunshangdongshi.logistics.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "app.logistics.provider",
        havingValue = "unavailable",
        matchIfMissing = true
)
public class UnavailableLogisticsGateway implements LogisticsGateway {
    @Override
    public TrackingResult query(String carrierCode, String trackingNo) {
        throw new BusinessException(ErrorCode.CONFLICT, "物流查询服务尚未配置");
    }
}
