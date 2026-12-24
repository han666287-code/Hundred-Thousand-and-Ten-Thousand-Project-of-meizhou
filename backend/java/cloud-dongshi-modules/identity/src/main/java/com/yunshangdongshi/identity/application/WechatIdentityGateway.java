package com.yunshangdongshi.identity.application;

public interface WechatIdentityGateway {
    WechatIdentity exchange(String code);

    record WechatIdentity(String appId, String openId, String unionId) {
    }
}
