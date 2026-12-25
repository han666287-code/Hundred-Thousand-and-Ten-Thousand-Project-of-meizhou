package com.yunshangdongshi.wallet.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.wallet.domain.WalletLedgerRecord;
import com.yunshangdongshi.wallet.persistence.TeacherWalletReportMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TeacherWalletReportService {
    private final PermissionService permissionService;
    private final TeacherWalletReportMapper mapper;
    private final WalletCommandValidator validator;

    public TeacherWalletReportService(
            PermissionService permissionService,
            TeacherWalletReportMapper mapper,
            WalletCommandValidator validator
    ) {
        this.permissionService = permissionService;
        this.mapper = mapper;
        this.validator = validator;
    }

    public List<WalletLedgerRecord> ledger(
            long operatorUserId,
            ReportQuery query
    ) {
        if (query == null || query.organizationId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "组织编号不能为空");
        }
        permissionService.requireAccess(
                operatorUserId,
                "teacher:wallet:report:read",
                query.organizationId(),
                null,
                null
        );
        if (query.fromTime() != null && query.toTime() != null
                && !query.fromTime().isBefore(query.toTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "报表时间范围不合法");
        }
        String businessType = query.businessType() == null
                || query.businessType().isBlank()
                ? null : validator.businessType(query.businessType());
        String entryType = query.entryType() == null || query.entryType().isBlank()
                ? null : normalizedCode(query.entryType(), "分录类型", 24);
        return mapper.selectLedger(
                query.organizationId(),
                query.teacherId(),
                businessType,
                entryType,
                query.fromTime(),
                query.toTime(),
                Math.min(Math.max(query.limit() == null ? 100 : query.limit(), 1), 200)
        );
    }

    private String normalizedCode(String value, String name, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "不能为空");
        }
        String normalized = value.trim().toUpperCase();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "过长");
        }
        return normalized;
    }

    public record ReportQuery(
            Long organizationId,
            Long teacherId,
            String businessType,
            String entryType,
            LocalDateTime fromTime,
            LocalDateTime toTime,
            Integer limit
    ) {
    }
}
