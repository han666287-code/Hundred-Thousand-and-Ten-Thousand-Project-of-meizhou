package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.domain.PaymentReconciliationBatchRecord;
import com.yunshangdongshi.payment.domain.PaymentReconciliationItemRecord;
import com.yunshangdongshi.payment.persistence.PaymentReconciliationPersistenceMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PaymentReconciliationQueueService {
    public static final String READ_PERMISSION =
            "payment:reconciliation:read";
    public static final String RESOLVE_PERMISSION =
            "payment:reconciliation:resolve";

    private final PaymentReconciliationPersistenceMapper mapper;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public PaymentReconciliationQueueService(
            PaymentReconciliationPersistenceMapper mapper,
            PermissionService permissionService,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.auditService = auditService;
    }

    public DailyReconciliationView batch(long operatorUserId, String batchNo) {
        permissionService.requireAccess(
                operatorUserId, READ_PERMISSION, null, null, null
        );
        PaymentReconciliationBatchRecord batch = mapper.selectBatchByNo(
                requiredText(batchNo, "批次编号", 64)
        );
        if (batch == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return view(batch, false);
    }

    public List<PaymentReconciliationItemRecord> queue(
            long operatorUserId,
            String status,
            String reconciliationType,
            int limit
    ) {
        permissionService.requireAccess(
                operatorUserId, READ_PERMISSION, null, null, null
        );
        String normalizedStatus = status == null || status.isBlank()
                ? "OPEN" : status.trim().toUpperCase();
        if (!List.of("OPEN", "RESOLVED", "MATCHED")
                .contains(normalizedStatus)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "差异状态不合法");
        }
        String normalizedType = reconciliationType == null
                || reconciliationType.isBlank()
                ? null : reconciliationType.trim().toUpperCase();
        if (normalizedType != null
                && !List.of("PAYMENT", "REFUND").contains(normalizedType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "对账类型不合法");
        }
        return mapper.selectQueue(
                normalizedStatus,
                normalizedType,
                Math.min(Math.max(limit, 1), 200)
        );
    }

    @Transactional
    public ResolutionResult resolve(
            long operatorUserId,
            String itemNo,
            ResolutionRequest request
    ) {
        permissionService.requireAccess(
                operatorUserId, RESOLVE_PERMISSION, null, null, null
        );
        String normalizedItemNo = requiredText(itemNo, "差异编号", 64);
        if (request == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "处理说明不能为空");
        }
        String resolution = requiredText(
                request.resolution(), "处理说明", 1000
        );
        PaymentReconciliationItemRecord item =
                mapper.selectItemByNoForUpdate(normalizedItemNo);
        if (item == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if ("MATCHED".equals(item.status())) {
            throw new BusinessException(ErrorCode.CONFLICT, "匹配项不需要人工处理");
        }
        if ("RESOLVED".equals(item.status())) {
            if (!resolution.equals(item.resolution())) {
                throw new BusinessException(
                        ErrorCode.CONFLICT, "差异已处理且处理说明不一致"
                );
            }
            return new ResolutionResult(item, true);
        }
        if (mapper.resolve(
                normalizedItemNo, resolution, operatorUserId
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "差异状态已变化");
        }
        auditService.record(
                operatorUserId,
                null,
                null,
                "PAYMENT",
                "RESOLVE_PAYMENT_RECONCILIATION_ITEM",
                "PAYMENT_RECONCILIATION_ITEM",
                normalizedItemNo,
                "SUCCESS",
                resolution
        );
        return new ResolutionResult(
                mapper.selectItemByNo(normalizedItemNo),
                false
        );
    }

    public DailyReconciliationView view(
            PaymentReconciliationBatchRecord batch,
            boolean replayed
    ) {
        List<PaymentReconciliationItemRecord> items =
                mapper.selectItemsByBatchId(batch.id());
        int openCount = (int) items.stream()
                .filter(item -> "OPEN".equals(item.status()))
                .count();
        return new DailyReconciliationView(
                batch, items, openCount, replayed
        );
    }

    private String requiredText(String value, String name, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, name + "过长");
        }
        return normalized;
    }

    public record DailyReconciliationView(
            PaymentReconciliationBatchRecord batch,
            List<PaymentReconciliationItemRecord> items,
            int currentOpenCount,
            boolean replayed
    ) {
    }

    public record ResolutionRequest(String resolution) {
    }

    public record ResolutionResult(
            PaymentReconciliationItemRecord item,
            boolean replayed
    ) {
    }
}
