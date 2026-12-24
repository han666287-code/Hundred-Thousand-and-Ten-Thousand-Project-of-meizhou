package com.yunshangdongshi.identity.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class UnavailableWechatIdentityGateway implements WechatIdentityGateway {
    @Override
    public WechatIdentity exchange(String code) {
        throw new BusinessException(ErrorCode.CONFLICT, "微信登录参数尚未配置");
    }
}
