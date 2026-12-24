package com.yunshangdongshi.identity.application;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yunshangdongshi.identity.domain.ExternalAccount;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.identity.persistence.ExternalAccountMapper;
import com.yunshangdongshi.identity.persistence.IdentityUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class WechatAuthService {
    private final WechatIdentityGateway gateway;
    private final ExternalAccountMapper externalAccountMapper;
    private final IdentityUserMapper userMapper;
    private final AdminAuthService authService;

    public WechatAuthService(
            WechatIdentityGateway gateway,
            ExternalAccountMapper externalAccountMapper,
            IdentityUserMapper userMapper,
            AdminAuthService authService
    ) {
        this.gateway = gateway;
        this.externalAccountMapper = externalAccountMapper;
        this.userMapper = userMapper;
        this.authService = authService;
    }

    @Transactional
    public AdminAuthService.AuthTokens login(String code) {
        WechatIdentityGateway.WechatIdentity identity = gateway.exchange(code);
        ExternalAccount account = externalAccountMapper.selectOne(
                Wrappers.<ExternalAccount>lambdaQuery()
                        .eq(ExternalAccount::getChannel, "WECHAT")
                        .eq(ExternalAccount::getAppId, identity.appId())
                        .eq(ExternalAccount::getExternalUserId, identity.openId())
                        .eq(ExternalAccount::getStatus, "ACTIVE")
        );
        long userId;
        if (account == null) {
            IdentityUser user = new IdentityUser();
            user.setUserNo("USR-" + UUID.randomUUID());
            user.setStatus("ACTIVE");
            userMapper.insert(user);
            userId = user.getId();

            account = new ExternalAccount();
            account.setUserId(userId);
            account.setChannel("WECHAT");
            account.setAppId(identity.appId());
            account.setExternalUserId(identity.openId());
            account.setStatus("ACTIVE");
            externalAccountMapper.insert(account);
        } else {
            userId = account.getUserId();
        }
        return authService.createConsumerSession(userId);
    }
}
