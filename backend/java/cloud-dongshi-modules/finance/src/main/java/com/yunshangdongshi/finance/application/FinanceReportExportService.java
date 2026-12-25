package com.yunshangdongshi.finance.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.finance.domain.FinanceExportTaskRecord;
import com.yunshangdongshi.finance.persistence.FinanceExportTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class FinanceReportExportService {
    public static final String CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final FinanceReportQueryService queryService;
    private final FinanceReportExcelExporter excelExporter;
    private final FinanceExportTaskMapper taskMapper;
    private final AuditService auditService;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public FinanceReportExportService(
            FinanceReportQueryService queryService,
            FinanceReportExcelExporter excelExporter,
            FinanceExportTaskMapper taskMapper,
            AuditService auditService,
            Clock clock,
            PlatformTransactionManager transactionManager
    ) {
        this.queryService = queryService;
        this.excelExporter = excelExporter;
        this.taskMapper = taskMapper;
        this.auditService = auditService;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public FinanceExportFile export(
            long operatorUserId,
            FinanceReportQueryService.FinanceReportQuery request
    ) {
        FinanceReportQueryService.FinanceReportDataset dataset =
                queryService.loadForExport(operatorUserId, request);
        Instant generatedAt = clock.instant();
        byte[] content = excelExporter.export(dataset, generatedAt);
        String exportNo = "FEX-" + UUID.randomUUID();
        String fileName = "finance-report-"
                + DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
                        .withZone(ZoneOffset.UTC)
                        .format(generatedAt)
                + ".xlsx";
        String fileSha256 = sha256(content);
        LocalDateTime generatedUtc =
                LocalDateTime.ofInstant(generatedAt, ZoneOffset.UTC);
        FinanceExportTaskRecord task = new FinanceExportTaskRecord(
                exportNo,
                operatorUserId,
                dataset.scope().scopeType(),
                dataset.scope().requestedVillageId(),
                dataset.scope().effectiveDescription(),
                LocalDateTime.ofInstant(
                        request.fromInclusive(), ZoneOffset.UTC
                ),
                LocalDateTime.ofInstant(
                        request.toExclusive(), ZoneOffset.UTC
                ),
                FinanceReportQueryService.QUERY_VERSION,
                queryDigest(dataset, request),
                "COMPLETED",
                dataset.rows().size(),
                fileName,
                CONTENT_TYPE,
                content.length,
                fileSha256,
                generatedUtc,
                generatedUtc
        );
        transactionTemplate.executeWithoutResult(status -> {
            taskMapper.insert(task);
            auditService.record(
                    operatorUserId,
                    null,
                    dataset.scope().requestedVillageId(),
                    "FINANCE",
                    "EXPORT_FINANCE_REPORT",
                    "FINANCE_EXPORT_TASK",
                    exportNo,
                    "SUCCESS",
                    "scope=" + dataset.scope().effectiveDescription()
                            + ";from=" + request.fromInclusive()
                            + ";to=" + request.toExclusive()
                            + ";rows=" + dataset.rows().size()
            );
        });
        return new FinanceExportFile(
                exportNo,
                fileName,
                CONTENT_TYPE,
                content,
                task
        );
    }

    private String queryDigest(
            FinanceReportQueryService.FinanceReportDataset dataset,
            FinanceReportQueryService.FinanceReportQuery request
    ) {
        String normalized = FinanceReportQueryService.QUERY_VERSION
                + "|" + dataset.scope().effectiveDescription()
                + "|" + request.fromInclusive()
                + "|" + request.toExclusive();
        return sha256(normalized.getBytes(StandardCharsets.UTF_8));
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(content)
            );
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    public record FinanceExportFile(
            String exportNo,
            String fileName,
            String contentType,
            byte[] content,
            FinanceExportTaskRecord task
    ) {
    }
}
