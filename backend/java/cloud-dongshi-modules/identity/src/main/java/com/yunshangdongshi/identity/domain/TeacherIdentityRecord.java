package com.yunshangdongshi.identity.domain;

public record TeacherIdentityRecord(
        Long id,
        Long userId,
        Long organizationId,
        String status,
        String teacherNo,
        String prebuiltName
) {
}
