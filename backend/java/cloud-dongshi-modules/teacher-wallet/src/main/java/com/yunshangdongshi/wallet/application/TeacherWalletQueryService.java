package com.yunshangdongshi.wallet.application;

import com.yunshangdongshi.identity.application.TeacherDirectoryService;
import com.yunshangdongshi.identity.domain.TeacherIdentityRecord;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.wallet.domain.WalletAccountRecord;
import com.yunshangdongshi.wallet.domain.WalletAccountView;
import com.yunshangdongshi.wallet.domain.WalletLedgerRecord;
import com.yunshangdongshi.wallet.domain.WalletReconciliationView;
import com.yunshangdongshi.wallet.persistence.TeacherWalletMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class TeacherWalletQueryService {
    private final TeacherWalletMapper mapper;
    private final TeacherDirectoryService teacherDirectory;
    private final PermissionService permissionService;

    public TeacherWalletQueryService(
            TeacherWalletMapper mapper,
            TeacherDirectoryService teacherDirectory,
            PermissionService permissionService
    ) {
        this.mapper = mapper;
        this.teacherDirectory = teacherDirectory;
        this.permissionService = permissionService;
    }

    public WalletAccountView myWallet(long userId) {
        TeacherIdentityRecord teacher =
                teacherDirectory.requireActiveByUser(userId);
        return accountView(teacher.id(), teacher.organizationId());
    }

    public List<WalletLedgerRecord> myLedger(long userId, int limit) {
        TeacherIdentityRecord teacher =
                teacherDirectory.requireActiveByUser(userId);
        return mapper.selectLedger(teacher.id(), normalizeLimit(limit));
    }

    public WalletAccountView walletForAdmin(long operatorUserId, long teacherId) {
        TeacherIdentityRecord teacher = requireReadable(operatorUserId, teacherId);
        return accountView(teacher.id(), teacher.organizationId());
    }

    public List<WalletLedgerRecord> ledgerForAdmin(
            long operatorUserId,
            long teacherId,
            int limit
    ) {
        TeacherIdentityRecord teacher = requireReadable(operatorUserId, teacherId);
        return mapper.selectLedger(teacher.id(), normalizeLimit(limit));
    }

    public WalletReconciliationView reconcile(long operatorUserId, long teacherId) {
        TeacherIdentityRecord teacher = requireReadable(operatorUserId, teacherId);
        WalletAccountRecord account = mapper.selectAccount(teacher.id());
        if (account == null) {
            BigDecimal zero = BigDecimal.ZERO.setScale(2);
            return new WalletReconciliationView(
                    teacher.id(), zero, zero, zero, zero, 0, true
            );
        }
        TeacherWalletMapper.LedgerSummary summary =
                mapper.selectLedgerSummary(account.id());
        BigDecimal ledgerAvailable = summary.getAvailableSum() == null
                ? BigDecimal.ZERO.setScale(2)
                : summary.getAvailableSum().setScale(2);
        BigDecimal ledgerFrozen = summary.getFrozenSum() == null
                ? BigDecimal.ZERO.setScale(2)
                : summary.getFrozenSum().setScale(2);
        boolean balanced = account.availableBalance().compareTo(ledgerAvailable) == 0
                && account.frozenBalance().compareTo(ledgerFrozen) == 0;
        return new WalletReconciliationView(
                teacher.id(),
                account.availableBalance(),
                account.frozenBalance(),
                ledgerAvailable,
                ledgerFrozen,
                summary.getEntryCount(),
                balanced
        );
    }

    private TeacherIdentityRecord requireReadable(long operatorUserId, long teacherId) {
        TeacherIdentityRecord teacher = teacherDirectory.requireById(teacherId);
        permissionService.requireAccess(
                operatorUserId,
                "teacher:wallet:read",
                teacher.organizationId(),
                null,
                null
        );
        return teacher;
    }

    private WalletAccountView accountView(long teacherId, long organizationId) {
        WalletAccountRecord account = mapper.selectAccount(teacherId);
        return account == null
                ? WalletAccountView.notOpened(teacherId, organizationId)
                : WalletAccountView.from(account);
    }

    private int normalizeLimit(int limit) {
        return Math.min(Math.max(limit, 1), 200);
    }
}
