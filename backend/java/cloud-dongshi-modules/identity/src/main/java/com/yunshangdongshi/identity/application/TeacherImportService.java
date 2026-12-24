package com.yunshangdongshi.identity.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.domain.TeacherImportBatch;
import com.yunshangdongshi.identity.domain.TeacherImportRow;
import com.yunshangdongshi.identity.domain.TeacherProfile;
import com.yunshangdongshi.identity.persistence.TeacherImportMapper;
import com.yunshangdongshi.organization.application.PermissionService;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class TeacherImportService {
    private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");

    private final TeacherImportMapper mapper;
    private final PhoneCryptoService phoneCrypto;
    private final PermissionService permissionService;

    public TeacherImportService(
            TeacherImportMapper mapper,
            PhoneCryptoService phoneCrypto,
            PermissionService permissionService
    ) {
        this.mapper = mapper;
        this.phoneCrypto = phoneCrypto;
        this.permissionService = permissionService;
    }

    @Transactional
    public PreviewResult preview(
            long userId,
            long organizationId,
            String idempotencyKey,
            InputStream input
    ) {
        permissionService.requireAccess(userId, "teacher:import", organizationId, null, null);
        TeacherImportBatch existing = mapper.selectByIdempotencyKey(idempotencyKey);
        if (existing != null) {
            return new PreviewResult(existing, mapper.selectRows(existing.getId()));
        }

        byte[] bytes;
        try {
            bytes = input.readAllBytes();
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无法读取 Excel 文件");
        }
        List<ParsedRow> parsed = parse(bytes);
        Map<String, Long> phoneCounts = new HashMap<>();
        parsed.stream().filter(row -> row.mobile() != null)
                .forEach(row -> phoneCounts.merge(row.mobile(), 1L, Long::sum));

        List<TeacherImportRow> rows = new ArrayList<>();
        for (ParsedRow item : parsed) {
            TeacherImportRow row = new TeacherImportRow();
            row.setRowNumber(item.rowNumber());
            row.setTeacherNo(item.teacherNo());
            row.setTeacherName(item.name());
            if (item.mobile() != null) {
                row.setMobileHash(phoneCrypto.hash(item.mobile()));
                row.setMobileLast4(item.mobile().substring(item.mobile().length() - 4));
            }
            validateRow(row, item.mobile(), phoneCounts.get(item.mobile()), organizationId, userId);
            rows.add(row);
        }

        long valid = rows.stream().filter(row -> "VALID".equals(row.getValidationStatus())).count();
        TeacherImportBatch batch = new TeacherImportBatch();
        batch.setBatchNo("TIB-" + UUID.randomUUID());
        batch.setOrganizationId(organizationId);
        batch.setFileSha256(sha256(bytes));
        batch.setIdempotencyKey(idempotencyKey);
        batch.setTotalRows(rows.size());
        batch.setValidRows((int) valid);
        batch.setInvalidRows(rows.size() - (int) valid);
        mapper.insertBatch(batch, userId);

        for (TeacherImportRow row : rows) {
            row.setBatchId(batch.getId());
            mapper.insertRow(row);
        }
        return new PreviewResult(batch, rows);
    }

    @Transactional
    public void confirm(long userId, String batchNo) {
        TeacherImportBatch batch = mapper.selectByBatchNo(batchNo);
        if (batch == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        permissionService.requireAccess(userId, "teacher:import", batch.getOrganizationId(), null, null);
        if ("CONFIRMED".equals(batch.getStatus())) {
            return;
        }
        if (!"PREVIEWED".equals(batch.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "批次状态不可确认");
        }
        List<TeacherImportRow> rows = mapper.selectRows(batch.getId());
        for (TeacherImportRow row : rows) {
            if (!"VALID".equals(row.getValidationStatus())) {
                continue;
            }
            TeacherProfile teacher = new TeacherProfile();
            teacher.setTeacherNo(row.getTeacherNo());
            teacher.setOrganizationId(batch.getOrganizationId());
            teacher.setPrebuiltName(row.getTeacherName());
            teacher.setMobileHash(row.getMobileHash());
            teacher.setStatus("PENDING_ACTIVATION");
            mapper.insertTeacher(teacher);
            mapper.updateRowTeacher(row.getId(), teacher.getId());
        }
        if (mapper.confirmBatch(batch.getId(), userId) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "批次已被处理");
        }
    }

    private List<ParsedRow> parse(byte[] bytes) {
        try (Workbook workbook = WorkbookFactory.create(new java.io.ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            Row header = sheet.getRow(sheet.getFirstRowNum());
            if (header == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "Excel 缺少表头");
            }
            DataFormatter formatter = new DataFormatter();
            Map<String, Integer> columns = new HashMap<>();
            for (var cell : header) {
                columns.put(formatter.formatCellValue(cell).trim(), cell.getColumnIndex());
            }
            if (!columns.containsKey("姓名") || !columns.containsKey("手机号")) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "Excel 必须包含姓名和手机号列");
            }
            List<ParsedRow> rows = new ArrayList<>();
            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                String name = value(row, columns.get("姓名"), formatter);
                String mobile = value(row, columns.get("手机号"), formatter);
                String teacherNo = columns.containsKey("教师编号")
                        ? value(row, columns.get("教师编号"), formatter)
                        : null;
                if (blank(name) && blank(mobile) && blank(teacherNo)) {
                    continue;
                }
                rows.add(new ParsedRow(i + 1, teacherNo, name, mobile));
            }
            return rows;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Excel 文件格式不合法");
        }
    }

    private void validateRow(
            TeacherImportRow row,
            String mobile,
            Long duplicateCount,
            long organizationId,
            long userId
    ) {
        if (blank(row.getTeacherName())) {
            invalid(row, "NAME_REQUIRED", "姓名不能为空");
        } else if (mobile == null || !MOBILE.matcher(mobile).matches()) {
            invalid(row, "MOBILE_INVALID", "手机号格式不正确");
        } else if (duplicateCount != null && duplicateCount > 1) {
            invalid(row, "MOBILE_DUPLICATED_IN_BATCH", "同批手机号重复");
        } else if (mapper.countExistingTeacher(organizationId, row.getMobileHash()) > 0) {
            invalid(row, "TEACHER_EXISTS", "该手机号已存在教师记录");
        } else {
            row.setValidationStatus("VALID");
        }
    }

    private void invalid(TeacherImportRow row, String code, String message) {
        row.setValidationStatus("INVALID");
        row.setValidationCode(code);
        row.setValidationMessage(message);
    }

    private String value(Row row, Integer index, DataFormatter formatter) {
        if (index == null || row.getCell(index) == null) {
            return null;
        }
        return formatter.formatCellValue(row.getCell(index)).trim();
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private record ParsedRow(int rowNumber, String teacherNo, String name, String mobile) {
    }

    public record PreviewResult(TeacherImportBatch batch, List<TeacherImportRow> rows) {
    }
}
