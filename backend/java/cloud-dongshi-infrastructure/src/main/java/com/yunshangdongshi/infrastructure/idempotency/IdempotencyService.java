package com.yunshangdongshi.infrastructure.idempotency;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;

@Service
public class IdempotencyService {
    private static final int MAX_KEY_LENGTH = 100;

    private final IdempotencyMapper mapper;

    public IdempotencyService(IdempotencyMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional
    public boolean executeOnce(
            String scope,
            long principalId,
            String commandType,
            String idempotencyKey,
            String requestPayload,
            Runnable action
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()
                || idempotencyKey.trim().length() > MAX_KEY_LENGTH) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "幂等键不合法");
        }
        String key = idempotencyKey.trim();
        String requestHash = sha256(requestPayload == null ? "" : requestPayload);
        LocalDateTime expiresAt = LocalDateTime.now(ZoneOffset.UTC).plusHours(24);
        int inserted = mapper.insertPending(
                scope, principalId, commandType, key, requestHash, expiresAt
        );
        if (inserted == 0) {
            IdempotencyRecord existing = mapper.select(scope, principalId, commandType, key);
            if (existing == null) {
                throw new BusinessException(ErrorCode.CONFLICT, "幂等记录状态异常");
            }
            if (!requestHash.equals(existing.getRequestHash())) {
                throw new BusinessException(ErrorCode.CONFLICT, "相同幂等键对应了不同请求");
            }
            if (!"COMPLETED".equals(existing.getStatus())) {
                throw new BusinessException(ErrorCode.CONFLICT, "请求正在处理，请稍后重试");
            }
            return false;
        }
        action.run();
        IdempotencyRecord created = mapper.select(scope, principalId, commandType, key);
        if (created == null || mapper.markCompleted(created.getId()) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "幂等状态更新失败");
        }
        return true;
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(value.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }
}
