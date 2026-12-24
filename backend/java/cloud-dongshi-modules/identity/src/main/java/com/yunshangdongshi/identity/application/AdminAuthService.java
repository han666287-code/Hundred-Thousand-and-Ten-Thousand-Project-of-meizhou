package com.yunshangdongshi.identity.application;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.domain.IdentitySession;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.identity.domain.PasswordCredential;
import com.yunshangdongshi.identity.persistence.IdentitySessionMapper;
import com.yunshangdongshi.identity.persistence.IdentityUserMapper;
import com.yunshangdongshi.identity.persistence.PasswordCredentialMapper;
import com.yunshangdongshi.security.JwtTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
public class AdminAuthService {
    private final PasswordCredentialMapper credentialMapper;
    private final IdentityUserMapper userMapper;
    private final IdentitySessionMapper sessionMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public AdminAuthService(
            PasswordCredentialMapper credentialMapper,
            IdentityUserMapper userMapper,
            IdentitySessionMapper sessionMapper,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            Clock clock
    ) {
        this.credentialMapper = credentialMapper;
        this.userMapper = userMapper;
        this.sessionMapper = sessionMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.clock = clock;
    }

    @Transactional
    public AuthTokens login(String username, String password) {
        PasswordCredential credential = credentialMapper.selectOne(
                Wrappers.<PasswordCredential>lambdaQuery()
                        .eq(PasswordCredential::getUsername, username)
                        .eq(PasswordCredential::getStatus, "ACTIVE")
        );
        if (credential == null || !passwordEncoder.matches(password, credential.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        IdentityUser user = userMapper.selectById(credential.getUserId());
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不可用");
        }
        return createSession(user.getId(), "ADMIN");
    }

    @Transactional
    public AuthTokens refresh(String refreshToken) {
        String tokenHash = PhoneCryptoService.sha256(refreshToken);
        IdentitySession session = sessionMapper.selectOne(
                Wrappers.<IdentitySession>lambdaQuery()
                        .eq(IdentitySession::getRefreshTokenHash, tokenHash)
                        .eq(IdentitySession::getStatus, "ACTIVE")
        );
        LocalDateTime now = now();
        if (session == null || !session.getExpiresAt().isAfter(now)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "刷新令牌无效");
        }
        IdentityUser user = userMapper.selectById(session.getUserId());
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不可用");
        }
        String newRefresh = createRefreshToken();
        session.setRefreshTokenHash(PhoneCryptoService.sha256(newRefresh));
        session.setLastRefreshedAt(now);
        sessionMapper.updateById(session);
        return new AuthTokens(
                jwtTokenService.createAccessToken(user.getId(), session.getSessionNo()),
                newRefresh
        );
    }

    @Transactional
    public void revoke(String sessionNo) {
        IdentitySession session = sessionMapper.selectOne(
                Wrappers.<IdentitySession>lambdaQuery().eq(IdentitySession::getSessionNo, sessionNo)
        );
        if (session != null) {
            session.setStatus("REVOKED");
            session.setRevokedAt(now());
            sessionMapper.updateById(session);
        }
    }

    private AuthTokens createSession(long userId, String clientType) {
        LocalDateTime now = now();
        String refresh = createRefreshToken();
        IdentitySession session = new IdentitySession();
        session.setSessionNo("SES-" + java.util.UUID.randomUUID());
        session.setUserId(userId);
        session.setClientType(clientType);
        session.setRefreshTokenHash(PhoneCryptoService.sha256(refresh));
        session.setStatus("ACTIVE");
        session.setExpiresAt(now.plusDays(7));
        session.setLastRefreshedAt(now);
        sessionMapper.insert(session);
        return new AuthTokens(jwtTokenService.createAccessToken(userId, session.getSessionNo()), refresh);
    }

    @Transactional
    public AuthTokens createConsumerSession(long userId) {
        return createSession(userId, "MINIAPP");
    }

    private String createRefreshToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), java.time.ZoneOffset.UTC);
    }

    public record AuthTokens(String accessToken, String refreshToken) {
    }
}
