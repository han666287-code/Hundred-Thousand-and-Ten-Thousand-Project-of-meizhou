package com.yunshangdongshi.identity.application;

public interface PhoneVerificationGateway {
    String verifyAndGetPhone(String verificationToken);
}
