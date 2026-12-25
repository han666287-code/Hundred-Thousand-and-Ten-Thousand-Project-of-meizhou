package com.yunshangdongshi.payment.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.payment.domain.PaymentPlatformReconciliationFact;
import com.yunshangdongshi.payment.domain.PaymentReconciliationBatchRecord;
import com.yunshangdongshi.payment.persistence.PaymentReconciliationPersistenceMapper;
import com.yunshangdongshi.payment.persistence.PaymentReconciliationPlatformMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class DailyPaymentReconciliationService {
    public static final String RUN_PERMISSION = "payment:reconciliation:run";

    private final List<PaymentChannelStatementAdapter> adapters;
    private final PaymentReconciliationPlatformMapper platformMapper;
    private final PaymentReconciliationPersistenceMapper persistenceMapper;
    private final PaymentReconciliationComparator comparator;
    private final PaymentReconciliationDigestService digestService;
    private final PaymentReconciliationQueueService queueService;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public DailyPaymentReconciliationService(
            List<PaymentChannelStatementAdapter> adapters,
            PaymentReconciliationPlatformMapper platformMapper,
            PaymentReconciliationPersistenceMapper persistenceMapper,
            PaymentReconciliationComparator comparator,
            PaymentReconciliationDigestService digestService,
            PaymentReconciliationQueueService queueService,
            PermissionService permissionService,
            AuditService auditService,
            PlatformTransactionManager transactionManager,
            Clock clock
    ) {
        this.adapters = adapters;
        this.platformMapper = platformMapper;
        this.persistenceMapper = persistenceMapper;
        this.comparator = comparator;
        this.digestService = digestService;
        this.queueService = queueService;
        this.permissionService = permissionService;
        this.auditService = auditService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    public PaymentReconciliationQueueService.DailyReconciliationView run(
            long operatorUserId,
            DailyRunRequest request
    ) {
        permissionService.requireAccess(
                operatorUserId, RUN_PERMISSION, null, null, null
        );
        return execute(operatorUserId, request);
    }

    public PaymentReconciliationQueueService.DailyReconciliationView
            runScheduled(DailyRunRequest request) {
        return execute(null, request);
    }

    private PaymentReconciliationQueueService.DailyReconciliationView execute(
            Long operatorUserId,
            DailyRunRequest request
    ) {
        NormalizedRequest normalized = normalize(request);
        PaymentChannelStatementAdapter adapter = adapterFor(
                normalized.channel()
        );
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        if (normalized.businessDate().isAfter(today)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "不能对未来日期执行对账"
            );
        }

        PaymentChannelStatementAdapter.ChannelStatement statement =
                adapter.fetch(
                        normalized.businessDate(),
                        normalized.merchantConfigNo()
                );
        LocalDateTime from = normalized.businessDate().atStartOfDay();
        LocalDateTime to = normalized.businessDate()
                .plusDays(1)
                .atStartOfDay();
        List<PaymentPlatformReconciliationFact> platformPayments =
                platformMapper.selectPaymentFacts(
                        from,
                        to,
                        normalized.channel(),
                        normalized.merchantConfigNo()
                );
        List<PaymentPlatformReconciliationFact> platformRefunds =
                platformMapper.selectRefundFacts(
                        from,
                        to,
                        normalized.channel(),
                        normalized.merchantConfigNo()
                );
        String sourceDigest = digestService.sourceDigest(statement);
        String platformDigest = digestService.platformDigest(
                platformPayments, platformRefunds
        );
        String runKey = digestService.runKey(
                normalized.businessDate(),
                normalized.channel(),
                normalized.merchantConfigNo(),
                sourceDigest,
                platformDigest
        );
        PaymentReconciliationBatchRecord existing =
                persistenceMapper.selectBatchByRunKey(runKey);
        if (existing != null) {
            return queueService.view(existing, true);
        }

        PaymentReconciliationComparator.ComparisonResult comparison =
                comparator.compare(
                        statement, platformPayments, platformRefunds
                );
        String batchNo = "PRB-" + UUID.randomUUID();
        PaymentReconciliationBatchRecord batch =
                new PaymentReconciliationBatchRecord(
                        null,
                        batchNo,
                        "DAILY",
                        normalized.businessDate(),
                        normalized.channel(),
                        normalized.merchantConfigNo(),
                        adapter.sourceType(),
                        runKey,
                        sourceDigest,
                        platformDigest,
                        "COMPLETED",
                        statement.payments().size(),
                        platformPayments.size(),
                        comparison.matchedPayments(),
                        statement.refunds().size(),
                        platformRefunds.size(),
                        comparison.matchedRefunds(),
                        comparison.discrepancies(),
                        operatorUserId,
                        null,
                        null
                );
        try {
            transactionTemplate.executeWithoutResult(status ->
                    persist(
                            batch,
                            comparison.items(),
                            operatorUserId
                    )
            );
            PaymentReconciliationBatchRecord saved =
                    persistenceMapper.selectBatchByNo(batchNo);
            return queueService.view(saved, false);
        } catch (DuplicateKeyException exception) {
            PaymentReconciliationBatchRecord concurrent =
                    persistenceMapper.selectBatchByRunKey(runKey);
            if (concurrent == null) {
                throw new BusinessException(
                        ErrorCode.CONFLICT, "对账批次并发状态异常"
                );
            }
            return queueService.view(concurrent, true);
        }
    }

    private void persist(
            PaymentReconciliationBatchRecord batch,
            List<PaymentReconciliationComparator.ItemDraft> drafts,
            Long operatorUserId
    ) {
        persistenceMapper.insertBatch(batch);
        PaymentReconciliationBatchRecord saved =
                persistenceMapper.selectBatchByNo(batch.batchNo());
        if (saved == null) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR, "对账批次保存失败"
            );
        }
        for (PaymentReconciliationComparator.ItemDraft draft : drafts) {
            persistenceMapper.insertItem(
                    "RCI-" + UUID.randomUUID(),
                    saved.id(),
                    digestService.itemKey(draft),
                    draft.reconciliationType(),
                    draft.businessNo(),
                    draft.channelRecordNo(),
                    draft.platformRecordNo(),
                    draft.channelAmount(),
                    draft.platformAmount(),
                    draft.channelStatus(),
                    draft.platformStatus(),
                    draft.differenceType(),
                    draft.differenceSummary(),
                    "MATCHED".equals(draft.differenceType())
                            ? "MATCHED" : "OPEN"
            );
        }
        auditService.record(
                operatorUserId,
                null,
                null,
                "PAYMENT",
                "RUN_PAYMENT_RECONCILIATION",
                "PAYMENT_RECONCILIATION_BATCH",
                batch.batchNo(),
                "SUCCESS",
                "date=" + batch.businessDate()
                        + ";channel=" + batch.channel()
                        + ";discrepancies=" + batch.discrepancyCount()
        );
    }

    private PaymentChannelStatementAdapter adapterFor(String channel) {
        return adapters.stream()
                .filter(adapter -> adapter.channel().equalsIgnoreCase(channel))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.CONFLICT,
                        "当前支付渠道尚未接入对账适配器"
                ));
    }

    private NormalizedRequest normalize(DailyRunRequest request) {
        if (request == null || request.businessDate() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "对账日期不能为空");
        }
        String channel = requiredText(
                request.channel(), "对账渠道", 32
        ).toUpperCase();
        String merchant = request.merchantConfigNo() == null
                || request.merchantConfigNo().isBlank()
                ? null : requiredText(
                        request.merchantConfigNo(), "商户配置编号", 64
                );
        return new NormalizedRequest(
                request.businessDate(), channel, merchant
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

    public record DailyRunRequest(
            LocalDate businessDate,
            String channel,
            String merchantConfigNo
    ) {
    }

    private record NormalizedRequest(
            LocalDate businessDate,
            String channel,
            String merchantConfigNo
    ) {
    }
}
