package com.yunshangdongshi.logistics.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class UnavailableLogisticsGateway implements LogisticsGateway {
    @Override
    public TrackingResult query(String carrierCode, String trackingNo) {
        throw new BusinessException(ErrorCode.CONFLICT, "物流查询服务尚未配置");
    }
}
