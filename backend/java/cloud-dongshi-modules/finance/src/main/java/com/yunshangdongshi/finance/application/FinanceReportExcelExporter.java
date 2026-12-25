package com.yunshangdongshi.finance.application;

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
public class FinanceReportExcelExporter {
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> DETAIL_HEADERS = List.of(
            "订单号",
            "村庄ID",
            "订单状态",
            "支付状态",
            "履约状态",
            "下单时间(UTC)",
            "支付时间(UTC)",
            "商品金额",
            "运费",
            "订单应付",
            "实付金额",
            "微信实付",
            "虚拟币实付",
            "退款金额",
            "微信退款",
            "虚拟币退款",
            "佣金状态",
            "佣金比例",
            "佣金基数",
            "未舍入佣金应计",
            "已确认佣金调整",
            "待确认调整数"
    );

    public byte[] export(
            FinanceReportQueryService.FinanceReportDataset dataset,
            Instant generatedAt
    ) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            CellStyle headerStyle = headerStyle(workbook);
            writeSummary(workbook, dataset, generatedAt, headerStyle);
            writeDetails(workbook, dataset.rows(), headerStyle);
            workbook.write(output);
            return output.toByteArray();
        } catch (Exception exception) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR, "财务导出文件生成失败"
            );
        }
    }

    private void writeSummary(
            XSSFWorkbook workbook,
            FinanceReportQueryService.FinanceReportDataset dataset,
            Instant generatedAt,
            CellStyle headerStyle
    ) {
        Sheet sheet = workbook.createSheet("汇总");
        set(sheet, 0, 0, "云上东石财务事实汇总");
        set(sheet, 1, 0, "查询范围");
        set(sheet, 1, 1, dataset.scope().effectiveDescription());
        set(sheet, 2, 0, "生成时间(UTC)");
        set(sheet, 2, 1, TIME_FORMAT.format(
                LocalDateTime.ofInstant(generatedAt, ZoneOffset.UTC)
        ));
        set(sheet, 3, 0, "口径说明");
        set(sheet, 3, 1,
                "订单事实报表；不含手续费、舍入、自动结算或会计凭证结论"
                        + "（GAP-007/GAP-021）");

        Row header = sheet.createRow(5);
        header.createCell(0).setCellValue("指标");
        header.createCell(1).setCellValue("金额/数量");
        header.getCell(0).setCellStyle(headerStyle);
        header.getCell(1).setCellStyle(headerStyle);
        FinanceReportQueryService.FinanceReportSummary summary = dataset.summary();
        int row = 6;
        row = summaryRow(sheet, row, "订单数", summary.orderCount(), false);
        row = summaryRow(sheet, row, "已支付订单数", summary.paidOrderCount(), false);
        row = summaryRow(sheet, row, "商品金额", summary.goodsAmount(), true);
        row = summaryRow(sheet, row, "运费", summary.freightAmount(), true);
        row = summaryRow(sheet, row, "订单应付", summary.orderPayableAmount(), true);
        row = summaryRow(sheet, row, "实付金额", summary.paidAmount(), true);
        row = summaryRow(sheet, row, "微信实付", summary.paidWechatAmount(), true);
        row = summaryRow(sheet, row, "虚拟币实付", summary.paidVirtualAmount(), true);
        row = summaryRow(sheet, row, "成功退款", summary.refundAmount(), true);
        row = summaryRow(sheet, row, "微信退款", summary.refundWechatAmount(), true);
        row = summaryRow(sheet, row, "虚拟币退款", summary.refundVirtualAmount(), true);
        row = summaryRow(sheet, row, "佣金基数", summary.commissionBase(), true);
        summaryRow(sheet, row, "未舍入佣金应计", summary.accruedCommissionAmount(), true);
        summaryRow(sheet, row + 1, "已确认佣金调整",
                summary.confirmedCommissionAdjustmentAmount(), true);
        summaryRow(sheet, row + 2, "待确认调整数",
                summary.pendingCommissionAdjustmentCount(), false);
        fitSummary(sheet);
    }

    private void writeDetails(
            XSSFWorkbook workbook,
            List<FinanceReportQueryService.FinanceReportRowView> rows,
            CellStyle headerStyle
    ) {
        Sheet sheet = workbook.createSheet("明细");
        Row header = sheet.createRow(0);
        for (int index = 0; index < DETAIL_HEADERS.size(); index++) {
            Cell cell = header.createCell(index);
            cell.setCellValue(DETAIL_HEADERS.get(index));
            cell.setCellStyle(headerStyle);
        }
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            FinanceReportQueryService.FinanceReportRowView item = rows.get(rowIndex);
            Row row = sheet.createRow(rowIndex + 1);
            text(row, 0, item.orderNo());
            number(row, 1, item.villageId());
            text(row, 2, item.orderStatus());
            text(row, 3, item.paymentStatus());
            text(row, 4, item.deliveryStatus());
            time(row, 5, item.createdAt());
            time(row, 6, item.paidAt());
            decimal(row, 7, item.goodsAmount());
            decimal(row, 8, item.freightAmount());
            decimal(row, 9, item.orderPayableAmount());
            decimal(row, 10, item.paidAmount());
            decimal(row, 11, item.paidWechatAmount());
            decimal(row, 12, item.paidVirtualAmount());
            decimal(row, 13, item.refundAmount());
            decimal(row, 14, item.refundWechatAmount());
            decimal(row, 15, item.refundVirtualAmount());
            text(row, 16, item.accrualStatus());
            decimal(row, 17, item.commissionRate());
            decimal(row, 18, item.commissionBase());
            decimal(row, 19, item.accruedCommissionAmount());
            decimal(row, 20, item.confirmedCommissionAdjustmentAmount());
            number(row, 21, item.pendingCommissionAdjustmentCount());
        }
        fitDetails(sheet, DETAIL_HEADERS.size());
    }

    private int summaryRow(
            Sheet sheet,
            int rowIndex,
            String name,
            Number value,
            boolean decimal
    ) {
        Row row = sheet.createRow(rowIndex);
        row.createCell(0).setCellValue(name);
        if (value instanceof BigDecimal amount) {
            writeExactAmount(row, 1, amount);
        } else if (value != null) {
            row.createCell(1).setCellValue(value.doubleValue());
        } else if (decimal) {
            row.createCell(1).setCellValue(0D);
        } else {
            row.createCell(1).setCellValue("0");
        }
        return rowIndex + 1;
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
            return;
        }
        writeExactAmount(row, column, value);
    }

    private void writeExactAmount(Row row, int column, BigDecimal value) {
        if (value.scale() > 2) {
            row.createCell(column).setCellValue(value.toPlainString());
        } else {
            row.createCell(column).setCellValue(value.doubleValue());
        }
    }

    private void time(Row row, int column, LocalDateTime value) {
        if (value == null) {
            row.createCell(column).setCellValue("");
            return;
        }
        row.createCell(column).setCellValue(TIME_FORMAT.format(value));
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

    private void fitSummary(Sheet sheet) {
        sheet.setColumnWidth(0, 22 * 256);
        sheet.setColumnWidth(1, 72 * 256);
    }

    private void fitDetails(Sheet sheet, int columns) {
        sheet.setColumnWidth(0, 30 * 256);
        for (int index = 1; index < columns; index++) {
            sheet.setColumnWidth(index, 18 * 256);
        }
    }
}
