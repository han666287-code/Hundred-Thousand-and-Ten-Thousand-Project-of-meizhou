package com.yunshangdongshi.wallet.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.TeacherDirectoryService;
import com.yunshangdongshi.identity.domain.TeacherIdentityRecord;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.wallet.domain.WalletTransferRecord;
import com.yunshangdongshi.wallet.persistence.TeacherWalletTransferMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class TeacherWalletMigrationService {
    private final PermissionService permissionService;
    private final TeacherDirectoryService teacherDirectory;
    private final WalletCommandValidator validator;
    private final TeacherWalletService walletService;
    private final TeacherWalletTransferMapper transferMapper;
    private final AuditService auditService;

    public TeacherWalletMigrationService(
            PermissionService permissionService,
            TeacherDirectoryService teacherDirectory,
            WalletCommandValidator validator,
            TeacherWalletService walletService,
            TeacherWalletTransferMapper transferMapper,
            AuditService auditService
    ) {
        this.permissionService = permissionService;
        this.teacherDirectory = teacherDirectory;
        this.validator = validator;
        this.walletService = walletService;
        this.transferMapper = transferMapper;
        this.auditService = auditService;
    }

    @Transactional
    public MigrationResult migrate(long operatorUserId, MigrationRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "迁移参数不能为空");
        }
        String migrationNo = validator.businessNo(request.migrationNo());
        var amount = validator.amount(request.amount());
        String reason = validator.reason(request.reason());
        if (request.sourceTeacherId() == null || request.targetTeacherId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "迁移教师不能为空");
        }
        long sourceTeacherId = request.sourceTeacherId();
        long targetTeacherId = request.targetTeacherId();
        if (sourceTeacherId == targetTeacherId) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "原账号与目标账号不能相同");
        }
        TeacherIdentityRecord source = teacherDirectory.requireById(sourceTeacherId);
        TeacherIdentityRecord target = teacherDirectory.requireById(targetTeacherId);
        if (!source.organizationId().equals(target.organizationId())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "账号迁移仅允许在同一组织内执行"
            );
        }
        if ("CLOSED".equals(target.status())) {
            throw new BusinessException(ErrorCode.CONFLICT, "目标教师身份已关闭");
        }
        permissionService.requireAccess(
                operatorUserId,
                "teacher:wallet:migrate",
                source.organizationId(),
                null,
                null
        );

        WalletTransferRecord existing = transferMapper.selectByMigrationNo(migrationNo);
        if (existing != null) {
            assertReplay(existing, sourceTeacherId, targetTeacherId, amount);
            return new MigrationResult(existing, true);
        }

        var out = walletService.transferOut(
                sourceTeacherId,
                new TeacherWalletService.WalletCommand(
                        amount,
                        "ACCOUNT_MIGRATION",
                        migrationNo,
                        reason,
                        operatorUserId
                )
        );
        var in = walletService.transferIn(
                targetTeacherId,
                new TeacherWalletService.WalletCommand(
                        amount,
                        "ACCOUNT_MIGRATION",
                        migrationNo,
                        reason,
                        operatorUserId
                )
        );
        String transferNo = "TWT-" + UUID.randomUUID();
        transferMapper.insert(
                transferNo,
                migrationNo,
                sourceTeacherId,
                targetTeacherId,
                source.organizationId(),
                amount,
                reason,
                out.ledgerEntry().getLedgerNo(),
                in.ledgerEntry().getLedgerNo(),
                operatorUserId
        );
        auditService.record(
                operatorUserId,
                source.organizationId(),
                null,
                "TEACHER_WALLET",
                "MIGRATE_TEACHER_WALLET",
                "WALLET_TRANSFER",
                migrationNo,
                "SUCCESS",
                reason
        );
        return new MigrationResult(
                transferMapper.selectByMigrationNo(migrationNo), false
        );
    }

    private void assertReplay(
            WalletTransferRecord existing,
            long sourceTeacherId,
            long targetTeacherId,
            java.math.BigDecimal amount
    ) {
        if (existing.sourceTeacherId() != sourceTeacherId
                || existing.targetTeacherId() != targetTeacherId
                || existing.amount().compareTo(amount) != 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "迁移编号已用于其他账号迁移请求"
            );
        }
    }

    public record MigrationRequest(
            Long sourceTeacherId,
            Long targetTeacherId,
            java.math.BigDecimal amount,
            String migrationNo,
            String reason
    ) {
    }

    public record MigrationResult(
            WalletTransferRecord transfer,
            boolean replayed
    ) {
    }
}
