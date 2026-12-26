package com.yunshangdongshi.identity.application;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yunshangdongshi.identity.domain.IdentitySession;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.identity.persistence.IdentitySessionMapper;
import com.yunshangdongshi.identity.persistence.IdentityUserMapper;
import com.yunshangdongshi.security.AccessTokenSessionValidator;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Component
public class IdentityAccessTokenSessionValidator
        implements AccessTokenSessionValidator {
    private final IdentitySessionMapper sessionMapper;
    private final IdentityUserMapper userMapper;
    private final Clock clock;

    public IdentityAccessTokenSessionValidator(
            IdentitySessionMapper sessionMapper,
            IdentityUserMapper userMapper,
            Clock clock
    ) {
        this.sessionMapper = sessionMapper;
        this.userMapper = userMapper;
        this.clock = clock;
    }

    @Override
    public boolean isActive(long userId, String sessionNo) {
        if (sessionNo == null || sessionNo.isBlank()) {
            return false;
        }
        LocalDateTime now = LocalDateTime.ofInstant(
                clock.instant(), ZoneOffset.UTC
        );
        IdentitySession session = sessionMapper.selectOne(
                Wrappers.<IdentitySession>lambdaQuery()
                        .eq(IdentitySession::getSessionNo, sessionNo)
                        .eq(IdentitySession::getUserId, userId)
                        .eq(IdentitySession::getStatus, "ACTIVE")
                        .gt(IdentitySession::getExpiresAt, now)
        );
        if (session == null) {
            return false;
        }
        IdentityUser user = userMapper.selectById(userId);
        return user != null && "ACTIVE".equals(user.getStatus());
    }
}
