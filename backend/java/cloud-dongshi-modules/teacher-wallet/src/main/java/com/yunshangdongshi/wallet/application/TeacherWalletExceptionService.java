package com.yunshangdongshi.wallet.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.wallet.domain.WalletExceptionRecord;
import com.yunshangdongshi.wallet.persistence.TeacherWalletExceptionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TeacherWalletExceptionService {
    private final PermissionService permissionService;
    private final TeacherWalletExceptionMapper mapper;
    private final WalletCommandValidator validator;
    private final AuditService auditService;

    public TeacherWalletExceptionService(
            PermissionService permissionService,
            TeacherWalletExceptionMapper mapper,
            WalletCommandValidator validator,
            AuditService auditService
    ) {
        this.permissionService = permissionService;
        this.mapper = mapper;
        this.validator = validator;
        this.auditService = auditService;
    }

    public List<WalletExceptionRecord> list(
            long operatorUserId,
            long organizationId,
            String status,
            int limit
    ) {
        permissionService.requireAccess(
                operatorUserId,
                "teacher:wallet:read",
                organizationId,
                null,
                null
        );
        String normalizedStatus = status == null || status.isBlank()
                ? null : status.trim();
        return mapper.list(
                organizationId,
                normalizedStatus,
                Math.min(Math.max(limit, 1), 200)
        );
    }

    @Transactional
    public WalletExceptionRecord resolve(
            long operatorUserId,
            String exceptionNo,
            String resolution
    ) {
        WalletExceptionRecord exception = mapper.selectByExceptionNo(exceptionNo);
        if (exception == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        permissionService.requireAccess(
                operatorUserId,
                "teacher:wallet:correct:approve",
                exception.organizationId(),
                null,
                null
        );
        String reason = validator.reason(resolution);
        if (mapper.resolve(exceptionNo, reason, operatorUserId) != 1) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "虚拟币异常单不存在或已处理"
            );
        }
        auditService.record(
                operatorUserId,
                exception.organizationId(),
                null,
                "TEACHER_WALLET",
                "RESOLVE_WALLET_EXCEPTION",
                "WALLET_EXCEPTION",
                exceptionNo,
                "SUCCESS",
                reason
        );
        return mapper.selectByExceptionNo(exceptionNo);
    }
}
