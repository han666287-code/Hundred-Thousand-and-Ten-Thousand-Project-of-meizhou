package com.yunshangdongshi.wallet.domain;

import java.math.BigDecimal;

public record WalletAccountRecord(
        Long id,
        String accountNo,
        Long teacherId,
        Long organizationId,
        String currencyCode,
        BigDecimal availableBalance,
        BigDecimal frozenBalance,
        int version,
        String status
) {
}
