package com.yunshangdongshi.automobile.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class AutomobileReportExcelExporter {
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public byte[] exportLeads(
            List<LeadRow> rows,
            Instant fromInclusive,
            Instant toExclusive,
            Instant generatedAt
    ) {
        return workbook("线索明细", metadata(fromInclusive, toExclusive),
                List.of(
                        "线索号", "用户ID", "联系人", "手机号", "分配用户ID",
                        "分配状态", "咨询数", "试驾意向数", "最近跟进时间(UTC)",
                        "创建时间(UTC)", "更新时间(UTC)"
                ),
                rows,
                (row, index) -> {
                    text(row, 0, index.leadNo());
                    number(row, 1, index.userId());
                    text(row, 2, index.contactName());
                    text(row, 3, index.contactMobile());
                    number(row, 4, index.assignedUserId());
                    text(row, 5, index.assignmentStatus());
                    number(row, 6, index.consultationCount());
                    number(row, 7, index.testDriveCount());
                    time(row, 8, index.lastFollowUpAt());
                    time(row, 9, index.createdAt());
                    time(row, 10, index.updatedAt());
                },
                generatedAt
        );
    }

    public byte[] exportConsultations(
            List<ConsultationRow> rows,
            Instant fromInclusive,
            Instant toExclusive,
            Instant generatedAt
    ) {
        return workbook("咨询明细", metadata(fromInclusive, toExclusive),
                List.of(
                        "咨询号", "线索号", "车型ID", "品牌", "车型", "联系人",
                        "手机号", "咨询内容", "创建时间(UTC)"
                ),
                rows,
                (row, index) -> {
                    text(row, 0, index.consultationNo());
                    text(row, 1, index.leadNo());
                    number(row, 2, index.modelId());
                    text(row, 3, index.brandName());
                    text(row, 4, index.modelName());
                    text(row, 5, index.contactName());
                    text(row, 6, index.contactMobile());
                    text(row, 7, index.content());
                    time(row, 8, index.createdAt());
                },
                generatedAt
        );
    }

    public byte[] exportTestDrives(
            List<TestDriveRow> rows,
            Instant fromInclusive,
            Instant toExclusive,
            Instant generatedAt
    ) {
        return workbook("试驾意向明细", metadata(fromInclusive, toExclusive),
                List.of(
                        "试驾意向号", "线索号", "车型ID", "品牌", "车型", "联系人",
                        "手机号", "意向时间段", "备注", "状态", "创建时间(UTC)"
                ),
                rows,
                (row, index) -> {
                    text(row, 0, index.testDriveNo());
                    text(row, 1, index.leadNo());
                    number(row, 2, index.modelId());
                    text(row, 3, index.brandName());
                    text(row, 4, index.modelName());
                    text(row, 5, index.contactName());
                    text(row, 6, index.contactMobile());
                    text(row, 7, index.preferredTimeSlot());
                    text(row, 8, index.note());
                    text(row, 9, index.status());
                    time(row, 10, index.createdAt());
                },
                generatedAt
        );
    }

    public byte[] exportCampaignRegistrations(
            List<CampaignRegistrationRow> rows,
            Instant fromInclusive,
            Instant toExclusive,
            Instant generatedAt
    ) {
        return workbook("活动报名明细", metadata(fromInclusive, toExclusive),
                List.of(
                        "报名号", "活动编号", "活动标题", "规则版本", "车型ID",
                        "车型", "联系人", "手机号", "报名数据", "状态",
                        "创建时间(UTC)"
                ),
                rows,
                (row, index) -> {
                    text(row, 0, index.registrationNo());
                    text(row, 1, index.campaignNo());
                    text(row, 2, index.campaignTitle());
                    number(row, 3, index.campaignVersionNo());
                    number(row, 4, index.modelId());
                    text(row, 5, index.modelName());
                    text(row, 6, index.contactName());
                    text(row, 7, index.contactMobile());
                    text(row, 8, index.registrationDataJson());
                    text(row, 9, index.status());
                    time(row, 10, index.createdAt());
                },
                generatedAt
        );
    }

    public byte[] exportConversion(
            AutomobileReportService.ConversionReportView report
    ) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            CellStyle headerStyle = headerStyle(workbook);
            Sheet summary = workbook.createSheet("统计口径");
            set(summary, 0, 0, "广汽浏览/咨询/试驾意向转化事实");
            set(summary, 1, 0, "指标版本");
            set(summary, 1, 1, report.metricVersion());
            set(summary, 2, 0, "查询起止(UTC)");
            set(summary, 2, 1, metadata(
                    report.fromInclusive(),
                    report.toExclusive()
            ));
            set(summary, 3, 0, "车型过滤");
            set(summary, 3, 1, report.modelId() == null
                    ? "全部车型" : String.valueOf(report.modelId()));
            set(summary, 4, 0, "口径");
            set(summary, 4, 1,
                    "来源业务事实；不代表成交、预约确认、资格通过或正式经营考核");
            int rowIndex = 6;
            Row definitionHeader = summary.createRow(rowIndex++);
            definitionHeader.createCell(0).setCellValue("指标编码");
            definitionHeader.createCell(1).setCellValue("定义");
            definitionHeader.createCell(2).setCellValue("来源表");
            for (int column = 0; column < 3; column++) {
                definitionHeader.getCell(column).setCellStyle(headerStyle);
            }
            for (AutomobileReportService.MetricDefinitionView definition
                    : report.definitions()) {
                Row row = summary.createRow(rowIndex++);
                text(row, 0, definition.metricCode());
                text(row, 1, definition.definition());
                text(row, 2, definition.sourceTable());
            }
            set(summary, rowIndex + 1, 0, "生成时间(UTC)");
            set(summary, rowIndex + 1, 1, TIME_FORMAT.format(
                    LocalDateTime.ofInstant(
                            report.generatedAt(),
                            ZoneOffset.UTC
                    )
            ));
            summary.setColumnWidth(0, 28 * 256);
            summary.setColumnWidth(1, 90 * 256);
            summary.setColumnWidth(2, 32 * 256);

            Sheet details = workbook.createSheet("车型转化");
            String[] headers = {
                    "车型ID", "车型编号", "车型名称", "浏览次数",
                    "咨询数", "试驾意向数", "浏览转咨询率",
                    "浏览转试驾意向率", "咨询转试驾意向率"
            };
            Row detailHeader = details.createRow(0);
            for (int index = 0; index < headers.length; index++) {
                Cell cell = detailHeader.createCell(index);
                cell.setCellValue(headers[index]);
                cell.setCellStyle(headerStyle);
            }
            for (int index = 0; index < report.items().size(); index++) {
                AutomobileReportService.ConversionItemView item =
                        report.items().get(index);
                Row row = details.createRow(index + 1);
                number(row, 0, item.modelId());
                text(row, 1, item.modelNo());
                text(row, 2, item.modelName());
                number(row, 3, item.browseCount());
                number(row, 4, item.consultationCount());
                number(row, 5, item.testDriveRequestCount());
                decimal(row, 6, item.browseToConsultationRate());
                decimal(row, 7, item.browseToTestDriveRate());
                decimal(row, 8, item.consultationToTestDriveRate());
            }
            fit(details, headers.length);
            workbook.write(output);
            return output.toByteArray();
        } catch (Exception exception) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR, "广汽报表生成失败"
            );
        }
    }

    private <T> byte[] workbook(
            String sheetName,
            String metadataText,
            List<String> headers,
            List<T> rows,
            RowWriter<T> writer,
            Instant generatedAt
    ) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            CellStyle headerStyle = headerStyle(workbook);
            Sheet metadata = workbook.createSheet("导出说明");
            set(metadata, 0, 0, "广汽运营事实导出");
            set(metadata, 1, 0, "查询起止(UTC)");
            set(metadata, 1, 1, metadataText);
            set(metadata, 2, 0, "生成时间(UTC)");
            set(metadata, 2, 1, TIME_FORMAT.format(
                    LocalDateTime.ofInstant(generatedAt, ZoneOffset.UTC)
            ));
            set(metadata, 3, 0, "说明");
            set(metadata, 3, 1, "导出受权并审计；文件不持久化保存");
            metadata.setColumnWidth(0, 28 * 256);
            metadata.setColumnWidth(1, 90 * 256);

            Sheet sheet = workbook.createSheet(sheetName);
            Row header = sheet.createRow(0);
            for (int index = 0; index < headers.size(); index++) {
                Cell cell = header.createCell(index);
                cell.setCellValue(headers.get(index));
                cell.setCellStyle(headerStyle);
            }
            for (int index = 0; index < rows.size(); index++) {
                writer.write(sheet.createRow(index + 1), rows.get(index));
            }
            fit(sheet, headers.size());
            workbook.write(output);
            return output.toByteArray();
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR, "广汽报表生成失败"
            );
        }
    }

    private String metadata(Instant fromInclusive, Instant toExclusive) {
        return TIME_FORMAT.format(
                LocalDateTime.ofInstant(fromInclusive, ZoneOffset.UTC)
        ) + " - " + TIME_FORMAT.format(
                LocalDateTime.ofInstant(toExclusive, ZoneOffset.UTC)
        );
    }

    private void text(Row row, int column, String value) {
        row.createCell(column).setCellValue(value == null ? "" : value);
    }

    private void number(Row row, int column, Number value) {
        if (value == null) {
            row.createCell(column).setCellValue("");
        } else {
            row.createCell(column).setCellValue(value.doubleValue());
        }
    }

    private void decimal(Row row, int column, BigDecimal value) {
        if (value == null) {
            row.createCell(column).setCellValue("");
        } else {
            row.createCell(column).setCellValue(value.doubleValue());
        }
    }

    private void time(Row row, int column, LocalDateTime value) {
        if (value == null) {
            row.createCell(column).setCellValue("");
        } else {
            row.createCell(column).setCellValue(TIME_FORMAT.format(value));
        }
    }

    private void set(Sheet sheet, int rowIndex, int column, String value) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) {
            row = sheet.createRow(rowIndex);
        }
        row.createCell(column).setCellValue(value);
    }

    private CellStyle headerStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private void fit(Sheet sheet, int columns) {
        for (int index = 0; index < columns; index++) {
            sheet.setColumnWidth(index, 20 * 256);
        }
    }

    @FunctionalInterface
    private interface RowWriter<T> {
        void write(Row row, T item);
    }

    public record LeadRow(
            String leadNo,
            Long userId,
            String contactName,
            String contactMobile,
            Long assignedUserId,
            String assignmentStatus,
            int consultationCount,
            int testDriveCount,
            LocalDateTime lastFollowUpAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record ConsultationRow(
            String consultationNo,
            String leadNo,
            Long modelId,
            String brandName,
            String modelName,
            String contactName,
            String contactMobile,
            String content,
            LocalDateTime createdAt
    ) {
    }

    public record TestDriveRow(
            String testDriveNo,
            String leadNo,
            Long modelId,
            String brandName,
            String modelName,
            String contactName,
            String contactMobile,
            String preferredTimeSlot,
            String note,
            String status,
            LocalDateTime createdAt
    ) {
    }

    public record CampaignRegistrationRow(
            String registrationNo,
            String campaignNo,
            String campaignTitle,
            int campaignVersionNo,
            Long modelId,
            String modelName,
            String contactName,
            String contactMobile,
            String registrationDataJson,
            String status,
            LocalDateTime createdAt
    ) {
    }
}
