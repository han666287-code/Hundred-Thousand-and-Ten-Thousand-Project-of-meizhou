package com.yunshangdongshi.village.domain;

import java.time.LocalDateTime;

public record VillageManagerAssignmentRecord(
        Long id,
        Long villageId,
        String assignmentNo,
        Long userId,
        Long roleId,
        String roleCode,
        LocalDateTime effectiveFrom,
        LocalDateTime effectiveTo,
        String status,
        Long changedBy,
        String changeReason,
        LocalDateTime createdAt
) {
}
