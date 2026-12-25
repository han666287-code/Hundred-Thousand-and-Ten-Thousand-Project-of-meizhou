package com.yunshangdongshi.wallet.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.TeacherDirectoryService;
import com.yunshangdongshi.identity.domain.TeacherIdentityRecord;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.wallet.domain.WalletIssueBatchRecord;
import com.yunshangdongshi.wallet.domain.WalletIssueItemRecord;
import com.yunshangdongshi.wallet.persistence.TeacherWalletBatchMapper;
import com.yunshangdongshi.wallet.persistence.TeacherWalletExceptionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TeacherWalletBatchService {
    private final PermissionService permissionService;
    private final TeacherDirectoryService teacherDirectory;
    private final WalletCommandValidator validator;
    private final WalletRequestDigest digest;
    private final TeacherWalletBatchMapper batchMapper;
    private final TeacherWalletExceptionMapper exceptionMapper;
    private final TeacherWalletService walletService;
    private final AuditService auditService;

    public TeacherWalletBatchService(
            PermissionService permissionService,
            TeacherDirectoryService teacherDirectory,
            WalletCommandValidator validator,
            WalletRequestDigest digest,
            TeacherWalletBatchMapper batchMapper,
            TeacherWalletExceptionMapper exceptionMapper,
            TeacherWalletService walletService,
            AuditService auditService
    ) {
        this.permissionService = permissionService;
        this.teacherDirectory = teacherDirectory;
        this.validator = validator;
        this.digest = digest;
        this.batchMapper = batchMapper;
        this.exceptionMapper = exceptionMapper;
        this.walletService = walletService;
        this.auditService = auditService;
    }

    @Transactional
    public BatchView preview(
            long operatorUserId,
            String idempotencyKey,
            BatchRequest request
    ) {
        String key = required(idempotencyKey, "幂等键", 100);
        if (request == null || request.organizationId() == null || request.rows() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "发放批次参数不完整");
        }
        if (request.rows().isEmpty() || request.rows().size() > 500) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "发放批次行数必须在 1 到 500 之间"
            );
        }
        permissionService.requireAccess(
                operatorUserId,
                "teacher:wallet:issue:request",
                request.organizationId(),
                null,
                null
        );
        String reason = validator.reason(request.reason());
        String requestDigest = digest(request, reason);
        WalletIssueBatchRecord existing = batchMapper.selectByIdempotency(key);
        if (existing != null) {
            if (!existing.getRequestDigest().equals(requestDigest)) {
                throw new BusinessException(
                        ErrorCode.CONFLICT, "幂等键已用于其他发放批次"
                );
            }
            return view(existing);
        }

        List<PreviewItem> items = validateRows(
                request.organizationId(), request.rows()
        );
        int validRows = (int) items.stream()
                .filter(item -> "VALID".equals(item.validationStatus()))
                .count();
        String batchNo = "TWB-" + UUID.randomUUID();
        WalletIssueBatchRecord batch = new WalletIssueBatchRecord();
        batch.setBatchNo(batchNo);
        batch.setOrganizationId(request.organizationId());
        batch.setIdempotencyKey(key);
        batch.setRequestDigest(requestDigest);
        batch.setReason(reason);
        batch.setTotalRows(items.size());
        batch.setValidRows(validRows);
        batch.setInvalidRows(items.size() - validRows);
        batch.setCreatedBy(operatorUserId);
        batchMapper.insertBatch(batch);

        for (PreviewItem item : items) {
            batchMapper.insertItem(
                    batch.getId(),
                    item.rowNo(),
                    item.teacherId(),
                    item.amount(),
                    item.validationStatus(),
                    item.validationCode(),
                    item.validationMessage(),
                    "VALID".equals(item.validationStatus()) ? "PENDING" : "SKIPPED"
            );
            if ("INVALID".equals(item.validationStatus())) {
                recordException(
                        batchNo,
                        request.organizationId(),
                        item.teacherId(),
                        item.amount(),
                        "ISSUE_VALIDATION_FAILED",
                        item.validationMessage()
                );
            }
        }
        return view(batchMapper.selectByBatchNo(batchNo));
    }

    public BatchView view(long operatorUserId, String batchNo) {
        WalletIssueBatchRecord batch = requireBatch(batchNo);
        permissionService.requireAccess(
                operatorUserId,
                "teacher:wallet:read",
                batch.getOrganizationId(),
                null,
                null
        );
        return view(batch);
    }

    public BatchView confirm(long operatorUserId, String batchNo) {
        WalletIssueBatchRecord batch = requireBatch(batchNo);
        permissionService.requireAccess(
                operatorUserId,
                "teacher:wallet:issue:confirm",
                batch.getOrganizationId(),
                null,
                null
        );
        if ("COMPLETED".equals(batch.getStatus())
                || "COMPLETED_WITH_ERRORS".equals(batch.getStatus())) {
            return view(batch);
        }
        if (batchMapper.claimBatch(batchNo, operatorUserId) != 1) {
            WalletIssueBatchRecord current = requireBatch(batchNo);
            if ("COMPLETED".equals(current.getStatus())
                    || "COMPLETED_WITH_ERRORS".equals(current.getStatus())) {
                return view(current);
            }
            throw new BusinessException(ErrorCode.CONFLICT, "发放批次正在处理中");
        }

        int success = 0;
        int failed = 0;
        List<WalletIssueItemRecord> items = batchMapper.selectItems(batch.getId());
        for (WalletIssueItemRecord item : items) {
            if (!"VALID".equals(item.validationStatus())
                    || "SUCCESS".equals(item.resultStatus())) {
                continue;
            }
            String businessNo = batchNo + ":" + item.rowNo();
            try {
                var result = walletService.issue(
                        item.teacherId(),
                        new TeacherWalletService.WalletCommand(
                                item.amount(),
                                "ISSUE_BATCH",
                                businessNo,
                                batch.getReason(),
                                operatorUserId
                        )
                );
                batchMapper.updateItemResult(
                        item.id(), "SUCCESS", result.ledgerEntry().getLedgerNo(), null
                );
                success++;
            } catch (BusinessException exception) {
                failItem(
                        batch, item, businessNo, "ISSUE_FAILED", exception.getMessage()
                );
                failed++;
            } catch (RuntimeException exception) {
                failItem(
                        batch, item, businessNo, "ISSUE_SYSTEM_FAILED",
                        "系统处理异常，请人工核对"
                );
                failed++;
            }
        }
        String finalStatus = batch.getInvalidRows() > 0 || failed > 0
                ? "COMPLETED_WITH_ERRORS"
                : "COMPLETED";
        batchMapper.completeBatch(
                batch.getId(), finalStatus, success, failed
        );
        auditService.record(
                operatorUserId,
                null,
                batch.getOrganizationId(),
                "TEACHER_WALLET",
                "CONFIRM_ISSUE_BATCH",
                "WALLET_ISSUE_BATCH",
                batchNo,
                "SUCCESS",
                batch.getReason()
        );
        return view(requireBatch(batchNo));
    }

    public List<WalletIssueItemRecord> items(long operatorUserId, String batchNo) {
        return view(operatorUserId, batchNo).items();
    }

    private void failItem(
            WalletIssueBatchRecord batch,
            WalletIssueItemRecord item,
            String businessNo,
            String code,
            String message
    ) {
        String safeMessage = truncate(
                message == null || message.isBlank() ? "发放处理失败" : message,
                500
        );
        batchMapper.updateItemResult(
                item.id(), "FAILED", null, safeMessage
        );
        recordException(
                businessNo,
                batch.getOrganizationId(),
                item.teacherId(),
                item.amount(),
                code,
                safeMessage
        );
    }

    private void recordException(
            String businessNo,
            long organizationId,
            Long teacherId,
            BigDecimal amount,
            String code,
            String message
    ) {
        exceptionMapper.insert(
                "WEX-" + UUID.randomUUID(),
                "ISSUE_BATCH",
                businessNo,
                organizationId,
                teacherId,
                amount,
                code,
                truncate(message == null ? code : message, 500)
        );
    }

    private List<PreviewItem> validateRows(
            long organizationId,
            List<IssueRowRequest> rows
    ) {
        List<PreviewItem> result = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            int rowNo = index + 1;
            IssueRowRequest row = rows.get(index);
            if (row == null || row.teacherId() == null) {
                result.add(invalid(rowNo, null, null, "TEACHER_REQUIRED", "教师编号不能为空"));
                continue;
            }
            BigDecimal amount;
            try {
                amount = validator.amount(row.amount());
            } catch (BusinessException exception) {
                result.add(invalid(
                        rowNo, row.teacherId(), row.amount(),
                        "INVALID_AMOUNT", exception.getMessage()
                ));
                continue;
            }
            try {
                TeacherIdentityRecord teacher =
                        teacherDirectory.requireById(row.teacherId());
                if (!Long.valueOf(organizationId).equals(teacher.organizationId())) {
                    result.add(invalid(
                            rowNo, row.teacherId(), amount,
                            "ORGANIZATION_MISMATCH", "教师不属于当前组织"
                    ));
                } else if ("CLOSED".equals(teacher.status())) {
                    result.add(invalid(
                            rowNo, row.teacherId(), amount,
                            "TEACHER_CLOSED", "教师身份已关闭"
                    ));
                } else {
                    result.add(new PreviewItem(
                            rowNo, row.teacherId(), amount,
                            "VALID", null, null
                    ));
                }
            } catch (BusinessException exception) {
                result.add(invalid(
                        rowNo, row.teacherId(), amount,
                        "TEACHER_NOT_FOUND", "教师不存在"
                ));
            }
        }
        return result;
    }

    private PreviewItem invalid(
            int rowNo,
            Long teacherId,
            BigDecimal amount,
            String code,
            String message
    ) {
        return new PreviewItem(
                rowNo, teacherId, amount, "INVALID", code, message
        );
    }

    private String digest(BatchRequest request, String reason) {
        StringBuilder value = new StringBuilder()
                .append(request.organizationId()).append('|').append(reason);
        for (IssueRowRequest row : request.rows()) {
            value.append('|');
            if (row == null) {
                value.append("NULL");
            } else {
                value.append(row.teacherId()).append(':').append(row.amount());
            }
        }
        return digest.sha256(value.toString());
    }

    private WalletIssueBatchRecord requireBatch(String batchNo) {
        WalletIssueBatchRecord batch = batchMapper.selectByBatchNo(batchNo);
        if (batch == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return batch;
    }

    private BatchView view(WalletIssueBatchRecord batch) {
        return new BatchView(
                batch,
                batchMapper.selectItems(batch.getId())
        );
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

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private record PreviewItem(
            int rowNo,
            Long teacherId,
            BigDecimal amount,
            String validationStatus,
            String validationCode,
            String validationMessage
    ) {
    }

    public record IssueRowRequest(Long teacherId, BigDecimal amount) {
    }

    public record BatchRequest(
            Long organizationId,
            String reason,
            List<IssueRowRequest> rows
    ) {
    }

    public record BatchView(
            WalletIssueBatchRecord batch,
            List<WalletIssueItemRecord> items
    ) {
    }
}
