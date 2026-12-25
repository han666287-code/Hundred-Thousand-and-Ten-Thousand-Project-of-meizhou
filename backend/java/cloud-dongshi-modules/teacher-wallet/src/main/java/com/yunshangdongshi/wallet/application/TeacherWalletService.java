package com.yunshangdongshi.wallet.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.TeacherDirectoryService;
import com.yunshangdongshi.identity.domain.TeacherIdentityRecord;
import com.yunshangdongshi.wallet.domain.WalletAccountRecord;
import com.yunshangdongshi.wallet.domain.WalletAccountView;
import com.yunshangdongshi.wallet.domain.WalletLedgerRecord;
import com.yunshangdongshi.wallet.domain.WalletOperationResult;
import com.yunshangdongshi.wallet.persistence.TeacherWalletMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class TeacherWalletService {
    private final TeacherWalletMapper mapper;
    private final TeacherDirectoryService teacherDirectory;
    private final WalletCommandValidator validator;

    public TeacherWalletService(
            TeacherWalletMapper mapper,
            TeacherDirectoryService teacherDirectory,
            WalletCommandValidator validator
    ) {
        this.mapper = mapper;
        this.teacherDirectory = teacherDirectory;
        this.validator = validator;
    }

    @Transactional
    public WalletOperationResult issue(long teacherId, WalletCommand command) {
        return apply(teacherId, EntryType.ISSUE, command);
    }

    @Transactional
    public WalletOperationResult freeze(long teacherId, WalletCommand command) {
        return apply(teacherId, EntryType.FREEZE, command);
    }

    @Transactional
    public WalletOperationResult confirm(long teacherId, WalletCommand command) {
        return apply(teacherId, EntryType.CONFIRM, command);
    }

    @Transactional
    public WalletOperationResult release(long teacherId, WalletCommand command) {
        return apply(teacherId, EntryType.RELEASE, command);
    }

    @Transactional
    public WalletOperationResult consume(long teacherId, WalletCommand command) {
        return apply(teacherId, EntryType.CONSUME, command);
    }

    @Transactional
    public WalletOperationResult refund(long teacherId, WalletCommand command) {
        return apply(teacherId, EntryType.REFUND, command);
    }

    @Transactional
    public WalletOperationResult transferOut(long teacherId, WalletCommand command) {
        return apply(teacherId, EntryType.TRANSFER_OUT, command);
    }

    @Transactional
    public WalletOperationResult transferIn(long teacherId, WalletCommand command) {
        return apply(teacherId, EntryType.TRANSFER_IN, command);
    }

    @Transactional
    public WalletOperationResult correctionCredit(long teacherId, WalletCommand command) {
        return apply(teacherId, EntryType.CORRECTION_CREDIT, command);
    }

    @Transactional
    public WalletOperationResult correctionDebit(long teacherId, WalletCommand command) {
        return apply(teacherId, EntryType.CORRECTION_DEBIT, command);
    }

    private WalletOperationResult apply(
            long teacherId,
            EntryType entryType,
            WalletCommand command
    ) {
        TeacherIdentityRecord teacher = teacherDirectory.requireById(teacherId);
        if ("CLOSED".equals(teacher.status())
                && entryType != EntryType.TRANSFER_OUT) {
            throw new BusinessException(ErrorCode.CONFLICT, "教师身份已关闭");
        }
        if (requiresActive(entryType) && !"ACTIVE".equals(teacher.status())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "教师身份尚未激活，不能使用虚拟币"
            );
        }
        WalletCommandValidator.ValidatedCommand input = validator.validate(command);
        WalletAccountRecord account = lockedAccount(teacher);
        if (!"ACTIVE".equals(account.status())) {
            throw new BusinessException(ErrorCode.CONFLICT, "虚拟币账户状态异常");
        }

        List<WalletLedgerRecord> entries = mapper.selectReferenceEntries(
                account.id(), input.businessType(), input.businessNo()
        );
        WalletLedgerRecord existing = entries.stream()
                .filter(entry -> entryType.name().equals(entry.getEntryType()))
                .findFirst()
                .orElse(null);
        if (existing != null) {
            assertReplay(existing, entryType, input.amount());
            return new WalletOperationResult(
                    WalletAccountView.from(account), existing, true
            );
        }
        validateLifecycle(entries, entryType, input.amount());

        BigDecimal availableBefore = account.availableBalance();
        BigDecimal frozenBefore = account.frozenBalance();
        BigDecimal deltaAvailable = deltaAvailable(entryType, input.amount());
        BigDecimal deltaFrozen = deltaFrozen(entryType, input.amount());
        BigDecimal availableAfter = availableBefore.add(deltaAvailable);
        BigDecimal frozenAfter = frozenBefore.add(deltaFrozen);
        if (availableAfter.signum() < 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "虚拟币可用余额不足");
        }
        if (frozenAfter.signum() < 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "虚拟币冻结余额不足");
        }
        if (mapper.updateBalance(
                account.id(), availableAfter, frozenAfter, account.version()
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "虚拟币账户并发状态冲突");
        }

        WalletLedgerRecord ledger = new WalletLedgerRecord();
        ledger.setLedgerNo("TWL-" + UUID.randomUUID());
        ledger.setAccountId(account.id());
        ledger.setTeacherId(account.teacherId());
        ledger.setOrganizationId(account.organizationId());
        ledger.setBusinessType(input.businessType());
        ledger.setBusinessNo(input.businessNo());
        ledger.setEntryType(entryType.name());
        ledger.setDeltaAvailable(deltaAvailable);
        ledger.setDeltaFrozen(deltaFrozen);
        ledger.setAvailableBefore(availableBefore);
        ledger.setAvailableAfter(availableAfter);
        ledger.setFrozenBefore(frozenBefore);
        ledger.setFrozenAfter(frozenAfter);
        ledger.setReason(input.reason());
        ledger.setOperatorUserId(input.operatorUserId());
        mapper.insertLedger(ledger);

        WalletAccountRecord updated = new WalletAccountRecord(
                account.id(),
                account.accountNo(),
                account.teacherId(),
                account.organizationId(),
                account.currencyCode(),
                availableAfter,
                frozenAfter,
                account.version() + 1,
                account.status()
        );
        return new WalletOperationResult(
                WalletAccountView.from(updated), ledger, false
        );
    }

    private WalletAccountRecord lockedAccount(TeacherIdentityRecord teacher) {
        if (mapper.selectAccount(teacher.id()) == null) {
            mapper.insertAccountIgnore(
                    "TWA-" + UUID.randomUUID(),
                    teacher.id(),
                    teacher.organizationId()
            );
        }
        WalletAccountRecord account = mapper.selectAccountForUpdate(teacher.id());
        if (account == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "虚拟币账户创建失败");
        }
        return account;
    }

    private void validateLifecycle(
            List<WalletLedgerRecord> entries,
            EntryType entryType,
            BigDecimal amount
    ) {
        if (entryType == EntryType.CONFIRM || entryType == EntryType.RELEASE) {
            WalletLedgerRecord freeze = entries.stream()
                    .filter(entry -> EntryType.FREEZE.name().equals(entry.getEntryType()))
                    .findFirst()
                    .orElse(null);
            if (freeze == null) {
                throw new BusinessException(ErrorCode.CONFLICT, "虚拟币尚未冻结");
            }
            boolean terminalExists = entries.stream().anyMatch(entry ->
                    EntryType.CONFIRM.name().equals(entry.getEntryType())
                            || EntryType.RELEASE.name().equals(entry.getEntryType())
            );
            if (terminalExists) {
                throw new BusinessException(ErrorCode.CONFLICT, "虚拟币冻结已处理");
            }
            if (freeze.getDeltaFrozen().abs().compareTo(amount) != 0) {
                throw new BusinessException(
                        ErrorCode.CONFLICT, "处理金额与原冻结金额不一致"
                );
            }
            return;
        }
        if (!entries.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "业务编号已用于其他虚拟币分录"
            );
        }
    }

    private void assertReplay(
            WalletLedgerRecord existing,
            EntryType entryType,
            BigDecimal amount
    ) {
        BigDecimal expectedAvailable = deltaAvailable(entryType, amount);
        BigDecimal expectedFrozen = deltaFrozen(entryType, amount);
        if (existing.getDeltaAvailable().compareTo(expectedAvailable) != 0
                || existing.getDeltaFrozen().compareTo(expectedFrozen) != 0) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "幂等业务编号与原分录金额不一致"
            );
        }
    }

    private boolean requiresActive(EntryType entryType) {
        return entryType != EntryType.ISSUE
                && entryType != EntryType.TRANSFER_IN
                && entryType != EntryType.TRANSFER_OUT
                && entryType != EntryType.CORRECTION_CREDIT;
    }

    private BigDecimal deltaAvailable(EntryType entryType, BigDecimal amount) {
        return switch (entryType) {
            case ISSUE, REFUND, RELEASE, TRANSFER_IN, CORRECTION_CREDIT -> amount;
            case FREEZE, CONSUME, TRANSFER_OUT, CORRECTION_DEBIT -> amount.negate();
            case CONFIRM -> BigDecimal.ZERO.setScale(2);
        };
    }

    private BigDecimal deltaFrozen(EntryType entryType, BigDecimal amount) {
        return switch (entryType) {
            case ISSUE, REFUND, CONSUME, TRANSFER_OUT, TRANSFER_IN,
                    CORRECTION_CREDIT, CORRECTION_DEBIT ->
                    BigDecimal.ZERO.setScale(2);
            case FREEZE -> amount;
            case CONFIRM, RELEASE -> amount.negate();
        };
    }

    private enum EntryType {
        ISSUE,
        CONSUME,
        FREEZE,
        CONFIRM,
        RELEASE,
        REFUND,
        TRANSFER_OUT,
        TRANSFER_IN,
        CORRECTION_CREDIT,
        CORRECTION_DEBIT
    }

    public record WalletCommand(
            BigDecimal amount,
            String businessType,
            String businessNo,
            String reason,
            Long operatorUserId
    ) {
    }
}
