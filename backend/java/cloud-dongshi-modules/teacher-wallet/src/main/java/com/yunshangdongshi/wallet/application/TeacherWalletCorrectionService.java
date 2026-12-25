package com.yunshangdongshi.wallet.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.TeacherDirectoryService;
import com.yunshangdongshi.identity.domain.TeacherIdentityRecord;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.wallet.domain.WalletCorrectionRecord;
import com.yunshangdongshi.wallet.persistence.TeacherWalletCorrectionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class TeacherWalletCorrectionService {
    private final PermissionService permissionService;
    private final TeacherDirectoryService teacherDirectory;
    private final WalletCommandValidator validator;
    private final WalletRequestDigest digest;
    private final TeacherWalletCorrectionMapper mapper;
    private final TeacherWalletService walletService;
    private final AuditService auditService;

    public TeacherWalletCorrectionService(
            PermissionService permissionService,
            TeacherDirectoryService teacherDirectory,
            WalletCommandValidator validator,
            WalletRequestDigest digest,
            TeacherWalletCorrectionMapper mapper,
            TeacherWalletService walletService,
            AuditService auditService
    ) {
        this.permissionService = permissionService;
        this.teacherDirectory = teacherDirectory;
        this.validator = validator;
        this.digest = digest;
        this.mapper = mapper;
        this.walletService = walletService;
        this.auditService = auditService;
    }

    @Transactional
    public WalletCorrectionRecord request(
            long operatorUserId,
            String idempotencyKey,
            CorrectionRequest request
    ) {
        String key = required(idempotencyKey, "幂等键", 100);
        if (request == null || request.teacherId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "纠正申请参数不完整");
        }
        String direction = direction(request.direction());
        BigDecimal amount = validator.amount(request.amount());
        String reason = validator.reason(request.reason());
        TeacherIdentityRecord teacher =
                teacherDirectory.requireById(request.teacherId());
        permissionService.requireAccess(
                operatorUserId,
                "teacher:wallet:correct:request",
                teacher.organizationId(),
                null,
                null
        );
        String requestDigest = digest.sha256(
                teacher.id() + "|" + direction + "|" + amount + "|" + reason
        );
        WalletCorrectionRecord existing = mapper.selectByIdempotency(key);
        if (existing != null) {
            if (!existing.requestDigest().equals(requestDigest)) {
                throw new BusinessException(
                        ErrorCode.CONFLICT, "幂等键已用于其他纠正申请"
                );
            }
            return existing;
        }
        String correctionNo = "TWC-" + UUID.randomUUID();
        mapper.insert(
                correctionNo,
                key,
                requestDigest,
                teacher.id(),
                teacher.organizationId(),
                direction,
                amount,
                reason,
                operatorUserId
        );
        auditService.record(
                operatorUserId,
                teacher.organizationId(),
                null,
                "TEACHER_WALLET",
                "REQUEST_WALLET_CORRECTION",
                "WALLET_CORRECTION",
                correctionNo,
                "SUCCESS",
                reason
        );
        return mapper.selectByCorrectionNo(correctionNo);
    }

    @Transactional
    public ReviewResult review(
            long operatorUserId,
            String correctionNo,
            ReviewRequest request
    ) {
        WalletCorrectionRecord correction = mapper.selectByCorrectionNo(correctionNo);
        if (correction == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        permissionService.requireAccess(
                operatorUserId,
                "teacher:wallet:correct:approve",
                correction.organizationId(),
                null,
                null
        );
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "审批参数不能为空");
        }
        String decision = decision(request.decision());
        String reviewReason = validator.reason(request.reason());
        String targetStatus = "APPROVE".equals(decision) ? "APPROVED" : "REJECTED";
        if (!"PENDING_REVIEW".equals(correction.status())) {
            if (targetStatus.equals(correction.status())) {
                return new ReviewResult(correction, true);
            }
            throw new BusinessException(ErrorCode.CONFLICT, "纠正申请已处理");
        }
        if (correction.requestedBy() == operatorUserId) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "纠正申请人与审批人不能相同"
            );
        }

        String ledgerNo = null;
        if ("APPROVE".equals(decision)) {
            var command = new TeacherWalletService.WalletCommand(
                    correction.amount(),
                    "MANUAL_CORRECTION",
                    correctionNo,
                    correction.reason(),
                    operatorUserId
            );
            var result = "CREDIT".equals(correction.direction())
                    ? walletService.correctionCredit(correction.teacherId(), command)
                    : walletService.correctionDebit(correction.teacherId(), command);
            ledgerNo = result.ledgerEntry().getLedgerNo();
        }
        if (mapper.review(
                correctionNo, targetStatus, operatorUserId, reviewReason, ledgerNo
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "纠正申请状态已变化");
        }
        auditService.record(
                operatorUserId,
                correction.organizationId(),
                null,
                "TEACHER_WALLET",
                "APPROVE".equals(decision)
                        ? "APPROVE_WALLET_CORRECTION"
                        : "REJECT_WALLET_CORRECTION",
                "WALLET_CORRECTION",
                correctionNo,
                "SUCCESS",
                reviewReason
        );
        return new ReviewResult(
                mapper.selectByCorrectionNo(correctionNo), false
        );
    }

    public List<WalletCorrectionRecord> list(
            long operatorUserId,
            long organizationId,
            Long teacherId,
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
                teacherId,
                normalizedStatus,
                Math.min(Math.max(limit, 1), 200)
        );
    }

    private String direction(String value) {
        String normalized = required(value, "纠正方向", 16).toUpperCase();
        if (!"CREDIT".equals(normalized) && !"DEBIT".equals(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "纠正方向不合法");
        }
        return normalized;
    }

    private String decision(String value) {
        String normalized = required(value, "审批结论", 16).toUpperCase();
        if (!"APPROVE".equals(normalized) && !"REJECT".equals(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "审批结论不合法");
        }
        return normalized;
    }

    private String required(String value, String name, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "过长");
        }
        return normalized;
    }

    public record CorrectionRequest(
            Long teacherId,
            String direction,
            BigDecimal amount,
            String reason
    ) {
    }

    public record ReviewRequest(String decision, String reason) {
    }

    public record ReviewResult(
            WalletCorrectionRecord correction,
            boolean replayed
    ) {
    }
}
