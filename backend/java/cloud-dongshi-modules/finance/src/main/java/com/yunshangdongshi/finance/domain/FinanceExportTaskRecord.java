package com.yunshangdongshi.finance.domain;

import java.time.LocalDateTime;

public record FinanceExportTaskRecord(
        String exportNo,
        long operatorUserId,
        String scopeType,
        Long requestedVillageId,
        String effectiveScope,
        LocalDateTime fromInclusive,
        LocalDateTime toExclusive,
        String queryVersion,
        String queryDigest,
        String status,
        long rowCount,
        String fileName,
        String contentType,
        long fileSize,
        String fileSha256,
        LocalDateTime createdAt,
        LocalDateTime completedAt
) {
}
