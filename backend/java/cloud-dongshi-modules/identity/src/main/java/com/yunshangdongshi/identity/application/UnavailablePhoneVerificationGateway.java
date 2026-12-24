package com.yunshangdongshi.identity.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.stereotype.Component;

@Component
public class UnavailablePhoneVerificationGateway implements PhoneVerificationGateway {
    @Override
    public String verifyAndGetPhone(String verificationToken) {
        throw new BusinessException(ErrorCode.CONFLICT, "手机号验证参数尚未配置");
    }
}
