package com.yunshangdongshi.wallet.domain;

import java.math.BigDecimal;

public record WalletReconciliationView(
        long teacherId,
        BigDecimal accountAvailableBalance,
        BigDecimal accountFrozenBalance,
        BigDecimal ledgerAvailableBalance,
        BigDecimal ledgerFrozenBalance,
        long ledgerEntryCount,
        boolean balanced
) {
}
