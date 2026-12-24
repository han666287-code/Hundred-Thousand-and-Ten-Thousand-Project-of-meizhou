package com.yunshangdongshi.identity.application;

import com.yunshangdongshi.identity.configuration.IdentitySecurityProperties;
import com.yunshangdongshi.identity.domain.TeacherImportBatch;
import com.yunshangdongshi.identity.persistence.TeacherImportMapper;
import com.yunshangdongshi.organization.application.PermissionService;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TeacherImportServiceTest {
    @Test
    void duplicatePhoneMarksAllRowsInvalidAndDoesNotCreateTeachers() throws Exception {
        TeacherImportMapper mapper = mock(TeacherImportMapper.class);
        PermissionService permissionService = mock(PermissionService.class);
        when(mapper.selectByIdempotencyKey("batch-key")).thenReturn(null);
        when(mapper.countExistingTeacher(anyLong(), any())).thenReturn(0);
        doAnswer(invocation -> {
            TeacherImportBatch batch = invocation.getArgument(0);
            batch.setId(10L);
            return 1;
        }).when(mapper).insertBatch(any(), eq(99L));
        PhoneCryptoService phoneCrypto = new PhoneCryptoService(
                new IdentitySecurityProperties(
                        Base64.getEncoder().encodeToString(
                                "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8)
                        ),
                        "0123456789abcdef0123456789abcdef"
                )
        );
        TeacherImportService service = new TeacherImportService(mapper, phoneCrypto, permissionService);

        var result = service.preview(
                99L,
                1L,
                "batch-key",
                new ByteArrayInputStream(workbook("张老师", "13800138000", "李老师", "13800138000"))
        );

        assertEquals(2, result.batch().getInvalidRows());
        assertEquals("MOBILE_DUPLICATED_IN_BATCH", result.rows().get(0).getValidationCode());
        assertEquals("MOBILE_DUPLICATED_IN_BATCH", result.rows().get(1).getValidationCode());
        verify(mapper, never()).insertTeacher(any());
    }

    private byte[] workbook(String... values) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("教师");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("姓名");
            header.createCell(1).setCellValue("手机号");
            for (int i = 0; i < values.length; i += 2) {
                Row row = sheet.createRow(i / 2 + 1);
                row.createCell(0).setCellValue(values[i]);
                row.createCell(1).setCellValue(values[i + 1]);
            }
            workbook.write(output);
            return output.toByteArray();
        }
    }
}
