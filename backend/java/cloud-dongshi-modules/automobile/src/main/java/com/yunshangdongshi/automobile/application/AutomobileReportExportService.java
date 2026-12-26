package com.yunshangdongshi.automobile.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.automobile.domain.AutomobileExportTaskRecord;
import com.yunshangdongshi.automobile.persistence.AutomobileReportMapper;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.PhoneCryptoService;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AutomobileReportExportService {
    public static final String EXPORT_PERMISSION = "automobile:report:export";
    public static final String CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final String RAW_RECORD_VERSION = "GAC_RAW_RECORD_V1";
    private static final Set<String> REPORT_TYPES = Set.of(
            "LEADS",
            "CONSULTATIONS",
            "TEST_DRIVES",
            "CAMPAIGN_REGISTRATIONS",
            "CONVERSION"
    );
    private static final DateTimeFormatter FILE_TIME =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final AutomobileReportMapper mapper;
    private final AutomobileReportService reportService;
    private final AutomobileReportExcelExporter exporter;
    private final PhoneCryptoService phoneCrypto;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public AutomobileReportExportService(
            AutomobileReportMapper mapper,
            AutomobileReportService reportService,
            AutomobileReportExcelExporter exporter,
            PhoneCryptoService phoneCrypto,
            PermissionService permissionService,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.reportService = reportService;
        this.exporter = exporter;
        this.phoneCrypto = phoneCrypto;
        this.permissionService = permissionService;
        this.auditService = auditService;
    }

    @Transactional
    public ExportFile export(long operatorUserId, ExportCommand command) {
        permissionService.requireAccess(
                operatorUserId,
                AutomobileCatalogService.READ_PERMISSION,
                null,
                null,
                null
        );
        permissionService.requireAccess(
                operatorUserId,
                EXPORT_PERMISSION,
                null,
                null,
                null
        );
        if (command == null || command.reportType() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "导出报表类型不能为空");
        }
        String reportType = command.reportType().trim();
        if (!REPORT_TYPES.contains(reportType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "导出报表类型不合法");
        }
        AutomobileReportService.ReportQuery reportQuery =
                new AutomobileReportService.ReportQuery(
                        command.fromInclusive(),
                        command.toExclusive(),
                        command.modelId()
                );
        AutomobileReportService.ValidatedRange range =
                reportService.validate(reportQuery);
        Instant generatedAt = Instant.now();
        int rowCount;
        String metricVersion;
        byte[] content;

        switch (reportType) {
            case "LEADS" -> {
                List<AutomobileReportExcelExporter.LeadRow> rows =
                        mapper.selectLeadsForReport(range.from(), range.to())
                                .stream().map(lead ->
                                        new AutomobileReportExcelExporter.LeadRow(
                                                lead.getLeadNo(),
                                                lead.getUserId(),
                                                lead.getContactName(),
                                                phoneCrypto.decrypt(
                                                        lead.getMobileEncrypted()
                                                ),
                                                lead.getAssignedUserId(),
                                                lead.getAssignedUserId() == null
                                                        ? "UNASSIGNED" : "ASSIGNED",
                                                lead.getConsultationCount(),
                                                lead.getTestDriveCount(),
                                                lead.getLastFollowUpAt(),
                                                lead.getCreatedAt(),
                                                lead.getUpdatedAt()
                                        )
                                ).toList();
                content = exporter.exportLeads(
                        rows,
                        command.fromInclusive(),
                        command.toExclusive(),
                        generatedAt
                );
                rowCount = rows.size();
                metricVersion = RAW_RECORD_VERSION;
            }
            case "CONSULTATIONS" -> {
                List<AutomobileReportExcelExporter.ConsultationRow> rows =
                        mapper.selectConsultationsForReport(
                                range.from(), range.to(), range.modelId()
                        ).stream().map(item ->
                                new AutomobileReportExcelExporter.ConsultationRow(
                                        item.getConsultationNo(),
                                        item.getLeadNo(),
                                        item.getModelId(),
                                        item.getBrandNameSnapshot(),
                                        item.getModelNameSnapshot(),
                                        item.getContactName(),
                                        phoneCrypto.decrypt(
                                                item.getMobileEncrypted()
                                        ),
                                        item.getContent(),
                                        item.getCreatedAt()
                                )
                        ).toList();
                content = exporter.exportConsultations(
                        rows,
                        command.fromInclusive(),
                        command.toExclusive(),
                        generatedAt
                );
                rowCount = rows.size();
                metricVersion = RAW_RECORD_VERSION;
            }
            case "TEST_DRIVES" -> {
                List<AutomobileReportExcelExporter.TestDriveRow> rows =
                        mapper.selectTestDrivesForReport(
                                range.from(), range.to(), range.modelId()
                        ).stream().map(item ->
                                new AutomobileReportExcelExporter.TestDriveRow(
                                        item.getTestDriveNo(),
                                        item.getLeadNo(),
                                        item.getModelId(),
                                        item.getBrandNameSnapshot(),
                                        item.getModelNameSnapshot(),
                                        item.getContactName(),
                                        phoneCrypto.decrypt(
                                                item.getMobileEncrypted()
                                        ),
                                        item.getPreferredTimeSlot(),
                                        item.getNote(),
                                        item.getStatus(),
                                        item.getCreatedAt()
                                )
                        ).toList();
                content = exporter.exportTestDrives(
                        rows,
                        command.fromInclusive(),
                        command.toExclusive(),
                        generatedAt
                );
                rowCount = rows.size();
                metricVersion = RAW_RECORD_VERSION;
            }
            case "CAMPAIGN_REGISTRATIONS" -> {
                List<AutomobileReportExcelExporter.CampaignRegistrationRow> rows =
                        mapper.selectRegistrationsForReport(
                                range.from(), range.to(), range.modelId()
                        ).stream().map(item ->
                                new AutomobileReportExcelExporter.CampaignRegistrationRow(
                                        item.getRegistrationNo(),
                                        item.getCampaignNo(),
                                        item.getCampaignTitleSnapshot(),
                                        item.getCampaignVersionNo(),
                                        item.getModelId(),
                                        item.getModelNameSnapshot(),
                                        item.getContactName(),
                                        phoneCrypto.decrypt(
                                                item.getMobileEncrypted()
                                        ),
                                        item.getRegistrationDataJson(),
                                        item.getStatus(),
                                        item.getCreatedAt()
                                )
                        ).toList();
                content = exporter.exportCampaignRegistrations(
                        rows,
                        command.fromInclusive(),
                        command.toExclusive(),
                        generatedAt
                );
                rowCount = rows.size();
                metricVersion = RAW_RECORD_VERSION;
            }
            case "CONVERSION" -> {
                AutomobileReportService.ConversionReportView report =
                        reportService.conversionReport(
                                operatorUserId,
                                reportQuery
                        );
                content = exporter.exportConversion(report);
                rowCount = report.items().size();
                metricVersion = report.metricVersion();
            }
            default -> throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "导出报表类型不合法"
            );
        }

        String exportNo = "AEX-" + UUID.randomUUID();
        String fileName = "gac-" + reportType.toLowerCase().replace('_', '-')
                + "-" + FILE_TIME.format(LocalDateTime.now(ZoneOffset.UTC))
                + ".xlsx";
        String sha256 = sha256(content);
        AutomobileExportTaskRecord task = new AutomobileExportTaskRecord();
        task.setExportNo(exportNo);
        task.setReportType(reportType);
        task.setOperatorUserId(operatorUserId);
        task.setFromInclusive(range.from());
        task.setToExclusive(range.to());
        task.setModelId(range.modelId());
        task.setMetricVersion(metricVersion);
        task.setQuerySummary(summary(reportQuery, metricVersion));
        task.setRowCount(rowCount);
        task.setFileName(fileName);
        task.setContentType(CONTENT_TYPE);
        task.setFileSize(content.length);
        task.setFileSha256(sha256);
        mapper.insertExportTask(task);
        auditService.record(
                operatorUserId,
                null,
                null,
                "AUTOMOBILE",
                "EXPORT_AUTOMOBILE_REPORT",
                "AUTOMOBILE_EXPORT_TASK",
                exportNo,
                "SUCCESS",
                task.getQuerySummary()
        );
        return new ExportFile(
                exportNo,
                fileName,
                CONTENT_TYPE,
                content,
                task
        );
    }

    private String summary(
            AutomobileReportService.ReportQuery query,
            String metricVersion
    ) {
        String value = "from=" + query.fromInclusive()
                + ";to=" + query.toExclusive()
                + ";modelId=" + query.modelId()
                + ";metricVersion=" + metricVersion;
        return value.length() > 1000 ? value.substring(0, 1000) : value;
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(content)
            );
        } catch (Exception exception) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR, "广汽报表摘要生成失败"
            );
        }
    }

    public record ExportCommand(
            String reportType,
            Instant fromInclusive,
            Instant toExclusive,
            Long modelId
    ) {
    }

    public record ExportFile(
            String exportNo,
            String fileName,
            String contentType,
            byte[] content,
            AutomobileExportTaskRecord task
    ) {
    }
}
