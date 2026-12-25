package com.yunshangdongshi.organization.domain;

public record OrganizationRecord(
        Long id,
        String organizationCode,
        String organizationName,
        String organizationType,
        Long parentId,
        String status
) {
}
