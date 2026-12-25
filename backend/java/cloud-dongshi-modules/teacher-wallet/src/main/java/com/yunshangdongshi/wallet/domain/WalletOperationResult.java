package com.yunshangdongshi.wallet.domain;

public record WalletOperationResult(
        WalletAccountView account,
        WalletLedgerRecord ledgerEntry,
        boolean replayed
) {
}
