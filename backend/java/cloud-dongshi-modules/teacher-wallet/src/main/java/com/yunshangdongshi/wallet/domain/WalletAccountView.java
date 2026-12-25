package com.yunshangdongshi.wallet.domain;

import java.math.BigDecimal;

public record WalletAccountView(
        String accountNo,
        Long teacherId,
        Long organizationId,
        String currencyCode,
        BigDecimal availableBalance,
        BigDecimal frozenBalance,
        BigDecimal totalBalance,
        int version,
        String status
) {
    public static WalletAccountView from(WalletAccountRecord account) {
        return new WalletAccountView(
                account.accountNo(),
                account.teacherId(),
                account.organizationId(),
                account.currencyCode(),
                account.availableBalance(),
                account.frozenBalance(),
                account.availableBalance().add(account.frozenBalance()),
                account.version(),
                account.status()
        );
    }

    public static WalletAccountView notOpened(long teacherId, long organizationId) {
        BigDecimal zero = BigDecimal.ZERO.setScale(2);
        return new WalletAccountView(
                null,
                teacherId,
                organizationId,
                "VIRTUAL_CNY",
                zero,
                zero,
                zero,
                0,
                "NOT_OPENED"
        );
    }
}
