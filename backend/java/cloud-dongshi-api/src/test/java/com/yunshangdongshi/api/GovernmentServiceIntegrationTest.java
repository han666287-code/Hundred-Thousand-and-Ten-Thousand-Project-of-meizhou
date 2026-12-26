package com.yunshangdongshi.api;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.tourism.application.GovernmentServiceColumnService;
import com.yunshangdongshi.tourism.application.GovernmentServiceColumnService.ColumnCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:government_p5;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=filesystem:../../../database/migrations",
        "app.payment.provider=sandbox",
        "app.product.schedule.enabled=false",
        "app.security.jwt.secret=0123456789abcdef0123456789abcdef",
        "app.security.jwt.issuer=test",
        "app.security.jwt.access-token-ttl=PT15M",
        "app.security.jwt.refresh-token-ttl=P7D",
        "app.security.phone.encryption-key-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.security.phone.hmac-key=0123456789abcdef0123456789abcdef"
})
class GovernmentServiceIntegrationTest {
    @Autowired
    private GovernmentServiceColumnService service;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long platformAdminId;
    private long regularUserId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM government_service_column");
        jdbcTemplate.update("""
                DELETE FROM org_role_permission
                WHERE role_id IN (
                    SELECT id FROM org_role
                    WHERE role_code IN (
                        'TEST_GOVERNMENT_MANAGE',
                        'TEST_GOVERNMENT_READ'
                    )
                )
                """);
        jdbcTemplate.update("""
                DELETE FROM org_role
                WHERE role_code IN (
                    'TEST_GOVERNMENT_MANAGE',
                    'TEST_GOVERNMENT_READ'
                )
                """);
        jdbcTemplate.update("DELETE FROM org_data_scope");
        jdbcTemplate.update("DELETE FROM org_user_role");
        jdbcTemplate.update("DELETE FROM identity_user");
        jdbcTemplate.update("DELETE FROM audit_event");

        platformAdminId = insertUser("USR-GOV-PLATFORM");
        grantGovernmentRole(
                platformAdminId,
                "TEST_GOVERNMENT_MANAGE",
                "government:read",
                "government:manage"
        );
        grantPlatformScope(platformAdminId);
        regularUserId = insertUser("USR-GOV-REGULAR");
    }

    @Test
    void disabledColumnsStayHiddenAndEnabledColumnsUseConfiguredOrder() {
        assertTrue(service.listPublicColumns().isEmpty());

        var second = service.createColumn(
                platformAdminId,
                externalCommand("医保服务入口", "https://example.gov.cn/medical", 2)
        );
        var first = service.createColumn(
                platformAdminId,
                informationCommand("办事指南", "政务公开信息", 1)
        );
        assertEquals("DISABLED", second.status());
        assertTrue(service.listPublicColumns().isEmpty());
        BusinessException hidden = assertThrows(
                BusinessException.class,
                () -> service.getPublicColumn(first.columnNo())
        );
        assertEquals(ErrorCode.NOT_FOUND, hidden.errorCode());

        service.updateColumn(
                platformAdminId,
                second.columnNo(),
                externalCommand("医保服务入口", "https://example.gov.cn/medical", 2)
                        .withStatus("ENABLED")
        );
        service.updateColumn(
                platformAdminId,
                first.columnNo(),
                informationCommand("办事指南", "政务公开信息", 1)
                        .withStatus("ENABLED")
        );
        var publicColumns = service.listPublicColumns();
        assertEquals(2, publicColumns.size());
        assertEquals("办事指南", publicColumns.get(0).title());
        assertEquals("医保服务入口", publicColumns.get(1).title());
        assertFalse(publicColumns.get(0).handlingAvailable());
        assertFalse(publicColumns.get(1).handlingAvailable());

        service.updateColumn(
                platformAdminId,
                first.columnNo(),
                informationCommand("办事指南", "政务公开信息", 1)
                        .withStatus("DISABLED")
        );
        assertEquals(1, service.listPublicColumns().size());
        BusinessException disabled = assertThrows(
                BusinessException.class,
                () -> service.getPublicColumn(first.columnNo())
        );
        assertEquals(ErrorCode.NOT_FOUND, disabled.errorCode());
    }

    @Test
    void externalRedirectRequiresSourceSubjectNoticeAndSafeAbsoluteUrl() {
        BusinessException badScheme = assertThrows(
                BusinessException.class,
                () -> service.createColumn(
                        platformAdminId,
                        new ColumnCommand(
                                "非法外部链接",
                                null,
                                "EXTERNAL_REDIRECT",
                                null,
                                "javascript:alert(1)",
                                "即将跳转",
                                "测试来源",
                                "测试主体",
                                "ENABLED",
                                1
                        )
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, badScheme.errorCode());
        BusinessException missingNotice = assertThrows(
                BusinessException.class,
                () -> service.createColumn(
                        platformAdminId,
                        new ColumnCommand(
                                "缺少提示",
                                null,
                                "EXTERNAL_REDIRECT",
                                null,
                                "https://example.gov.cn",
                                null,
                                "测试来源",
                                "测试主体",
                                "ENABLED",
                                1
                        )
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, missingNotice.errorCode());
        BusinessException missingSource = assertThrows(
                BusinessException.class,
                () -> service.createColumn(
                        platformAdminId,
                        new ColumnCommand(
                                "缺少来源",
                                null,
                                "EXTERNAL_REDIRECT",
                                null,
                                "https://example.gov.cn",
                                "即将跳转",
                                " ",
                                "测试主体",
                                "ENABLED",
                                1
                        )
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, missingSource.errorCode());

        var created = service.createColumn(
                platformAdminId,
                externalCommand(
                        "外部政务入口",
                        "https://example.gov.cn/service?from=dongshi",
                        1
                ).withStatus("ENABLED")
        );
        var publicColumn = service.getPublicColumn(created.columnNo());
        assertEquals("EXTERNAL_REDIRECT", publicColumn.accessType());
        assertEquals(
                "https://example.gov.cn/service?from=dongshi",
                publicColumn.externalUrl()
        );
        assertEquals("该服务由外部政务平台提供，本平台仅提供入口和跳转提示。",
                publicColumn.jumpNotice());
        assertEquals("平远县政务公开资料", publicColumn.sourceName());
        assertEquals("平远县政务服务数据管理局",
                publicColumn.responsibleSubject());
        assertNull(publicColumn.information());
        assertFalse(publicColumn.handlingAvailable());
    }

    @Test
    void informationModeAndPermissionSeparationNeverExposeFakeHandling() {
        BusinessException mixedMode = assertThrows(
                BusinessException.class,
                () -> service.createColumn(
                        platformAdminId,
                        new ColumnCommand(
                                "混合栏目",
                                null,
                                "INFORMATION",
                                "信息正文",
                                "https://example.gov.cn",
                                "跳转提示",
                                "测试来源",
                                "测试主体",
                                "ENABLED",
                                1
                        )
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, mixedMode.errorCode());
        var information = service.createColumn(
                platformAdminId,
                informationCommand("政务公开", "平台仅展示公开信息。", 1)
                        .withStatus("ENABLED")
        );
        assertEquals("平台仅展示公开信息。",
                service.getPublicColumn(information.columnNo()).information());
        assertFalse(service.getPublicColumn(
                information.columnNo()
        ).handlingAvailable());

        long readOnlyUserId = insertUser("USR-GOV-READ");
        grantGovernmentRole(
                readOnlyUserId,
                "TEST_GOVERNMENT_READ",
                "government:read"
        );
        grantPlatformScope(readOnlyUserId);
        assertEquals(1, service.listAdminColumns(readOnlyUserId).size());
        BusinessException readOnlyCreate = assertThrows(
                BusinessException.class,
                () -> service.createColumn(
                        readOnlyUserId,
                        informationCommand("只读越权", "不可创建", 2)
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, readOnlyCreate.errorCode());
        BusinessException regularRead = assertThrows(
                BusinessException.class,
                () -> service.listAdminColumns(regularUserId)
        );
        assertEquals(ErrorCode.FORBIDDEN, regularRead.errorCode());
    }

    private ColumnCommand externalCommand(
            String title,
            String url,
            int sortOrder
    ) {
        return new ColumnCommand(
                title,
                title + "入口",
                "EXTERNAL_REDIRECT",
                null,
                url,
                "该服务由外部政务平台提供，本平台仅提供入口和跳转提示。",
                "平远县政务公开资料",
                "平远县政务服务数据管理局",
                "DISABLED",
                sortOrder
        );
    }

    private ColumnCommand informationCommand(
            String title,
            String information,
            int sortOrder
    ) {
        return new ColumnCommand(
                title,
                title + "说明",
                "INFORMATION",
                information,
                null,
                null,
                "平远县政务公开资料",
                "平远县政务服务数据管理局",
                "DISABLED",
                sortOrder
        );
    }

    private long insertUser(String userNo) {
        jdbcTemplate.update("""
                INSERT INTO identity_user(user_no, nickname, status)
                VALUES (?, ?, 'ACTIVE')
                """, userNo, userNo);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM identity_user WHERE user_no = ?",
                Long.class,
                userNo
        );
    }

    private void grantGovernmentRole(
            long userId,
            String roleCode,
            String... permissions
    ) {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES (?, ?, 'ACTIVE')
                """, roleCode, roleCode);
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = ?",
                Long.class,
                roleCode
        );
        for (String permission : permissions) {
            jdbcTemplate.update("""
                    INSERT INTO org_role_permission(role_id, permission_id)
                    SELECT ?, id FROM org_permission WHERE permission_code = ?
                    """, roleId, permission);
        }
        jdbcTemplate.update("""
                INSERT INTO org_user_role(
                    user_id, role_id, granted_by, effective_from, status
                ) VALUES (?, ?, ?, ?, 'ACTIVE')
                """,
                userId,
                roleId,
                userId,
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1)
        );
    }

    private void grantPlatformScope(long userId) {
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type, permission_code,
                    effect, effective_from
                ) VALUES ('USER', ?, 'PLATFORM', NULL, 'ALLOW', ?)
                """,
                userId,
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1)
        );
    }
}
