package com.yunshangdongshi.wallet.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WalletExceptionRecord(
        Long id,
        String exceptionNo,
        String businessType,
        String businessNo,
        Long organizationId,
        Long teacherId,
        BigDecimal amount,
        String exceptionCode,
        String message,
        String status,
        String resolution,
        Long resolvedBy,
        LocalDateTime createdAt,
        LocalDateTime resolvedAt
) {
}
