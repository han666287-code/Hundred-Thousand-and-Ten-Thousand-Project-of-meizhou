package com.yunshangdongshi.security;

public interface AccessTokenSessionValidator {
    boolean isActive(long userId, String sessionNo);
}
