package com.yunshangdongshi.wallet.domain;

import java.math.BigDecimal;

public record WalletIssueItemRecord(
        Long id,
        Long batchId,
        int rowNo,
        Long teacherId,
        BigDecimal amount,
        String validationStatus,
        String validationCode,
        String validationMessage,
        String resultStatus,
        String ledgerNo,
        String failureReason
) {
}
