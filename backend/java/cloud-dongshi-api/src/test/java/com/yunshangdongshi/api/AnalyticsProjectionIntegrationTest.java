package com.yunshangdongshi.api;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.AdminAuthService;
import com.yunshangdongshi.system.application.AnalyticsProjectionService;
import com.yunshangdongshi.system.application.AnalyticsProjectionService.ProjectionRowPageView;
import com.yunshangdongshi.system.application.AnalyticsProjectionService.ProjectionSeriesView;
import com.yunshangdongshi.system.application.AnalyticsProjectionService.ProjectionSummaryPageView;
import com.yunshangdongshi.system.application.AnalyticsProjectionService.RebuildResultView;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:analytics_p5;MODE=MySQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.flyway.enabled=true",
                "spring.flyway.locations=filesystem:../../../database/migrations",
                "app.payment.provider=sandbox",
                "app.product.schedule.enabled=false",
                "app.notification.provider=disabled",
                "app.worker.enabled=false",
                "app.worker.payment-timeout.enabled=false",
                "app.worker.reconciliation.enabled=false",
                "app.security.jwt.secret=0123456789abcdef0123456789abcdef",
                "app.security.jwt.issuer=test",
                "app.security.jwt.access-token-ttl=PT15M",
                "app.security.jwt.refresh-token-ttl=P7D",
                "app.security.phone.encryption-key-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
                "app.security.phone.hmac-key=0123456789abcdef0123456789abcdef"
        }
)
class AnalyticsProjectionIntegrationTest {
    private static final LocalDate DAY_ONE = LocalDate.of(2026, 12, 20);
    private static final LocalDate DAY_TWO = LocalDate.of(2026, 12, 21);

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AdminAuthService adminAuthService;

    @Autowired
    private AnalyticsProjectionService service;

    private MockMvc mockMvc;
    private long platformId;
    private long managerOneId;
    private long managerTwoId;
    private long gacAdminId;
    private long regularUserId;
    private long buyerId;
    private long villageOneId;
    private long villageTwoId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity(springSecurityFilterChain))
                .build();
        cleanBusinessTables();
        villageOneId = insertVillage("V-ANALYTICS-1", "东石村");
        villageTwoId = insertVillage("V-ANALYTICS-2", "西石村");
        platformId = insertUser("USR-ANALYTICS-PLATFORM");
        managerOneId = insertUser("USR-ANALYTICS-MANAGER-1");
        managerTwoId = insertUser("USR-ANALYTICS-MANAGER-2");
        gacAdminId = insertUser("USR-ANALYTICS-GAC");
        regularUserId = insertUser("USR-ANALYTICS-REGULAR");
        buyerId = insertUser("USR-ANALYTICS-BUYER");
        grantPlatformRole(platformId);
        grantVillageManager(managerOneId, villageOneId);
        grantVillageManager(managerTwoId, villageTwoId);
        assignRole(gacAdminId, "GAC_ADMIN");
        seedSourceFacts();
    }

    @Test
    void rebuildProducesVersionedProjectionAndQueriesDoNotScanSources() {
        RebuildResultView first = service.rebuild(
                platformId,
                DAY_ONE,
                DAY_TWO
        );
        assertEquals(AnalyticsProjectionService.METRIC_VERSION,
                first.metricVersion());
        assertEquals(16, first.rowsWritten());
        assertEquals(12, service.definitions(platformId, null).size());
        assertEquals(16, projectionCount());

        ProjectionSummaryPageView all = service.summary(
                platformId,
                DAY_ONE,
                DAY_TWO,
                null,
                null,
                null,
                1,
                100
        );
        assertEquals(16, all.total());
        assertSeriesValue(all, "ORDER_CREATED_COUNT", "VILLAGE",
                villageOneId, "2");
        assertSeriesValue(all, "ORDER_PAYABLE_AMOUNT", "VILLAGE",
                villageOneId, "150");
        assertSeriesValue(all, "PAYMENT_SUCCESS_TRANSACTION_COUNT",
                "VILLAGE", villageOneId, "1");
        assertSeriesValue(all, "PAYMENT_SUCCESS_TRANSACTION_AMOUNT",
                "VILLAGE", villageOneId, "100");
        assertSeriesValue(all, "SHIPMENT_CREATED_COUNT", "VILLAGE",
                villageOneId, "1");
        assertSeriesValue(all, "AUTOMOBILE_MODEL_VIEW_COUNT", "GAC",
                0L, "2");
        assertSeriesValue(all, "ANNOUNCEMENT_PUBLISHED_COUNT",
                "PLATFORM", 0L, "1");
        assertSeriesValue(all, "SHARE_VISIT_COUNT", "VILLAGE",
                villageOneId, "2");
        assertSeriesValue(all, "SHARE_ORDER_ATTRIBUTION_COUNT",
                "VILLAGE", villageOneId, "1");

        ProjectionRowPageView detail = service.rows(
                platformId,
                DAY_ONE,
                DAY_TWO,
                "ORDER",
                "ORDER_CREATED_COUNT",
                villageOneId,
                1,
                20
        );
        assertEquals(1, detail.total());
        assertEquals(DAY_ONE, detail.items().get(0).businessDate());
        assertAmount("2", detail.items().get(0).metricValue());
        assertEquals(64, detail.items().get(0).sourceDigest().length());

        insertOrder(
                villageOneId,
                "ORD-ANALYTICS-LATE",
                "40.00",
                DAY_ONE.atTime(12, 0)
        );
        ProjectionSummaryPageView beforeRebuild = service.summary(
                platformId,
                DAY_ONE,
                DAY_TWO,
                "ORDER",
                "ORDER_CREATED_COUNT",
                villageOneId,
                1,
                20
        );
        assertSeriesValue(beforeRebuild, "ORDER_CREATED_COUNT",
                "VILLAGE", villageOneId, "2");

        RebuildResultView second = service.rebuild(
                platformId,
                DAY_ONE,
                DAY_TWO
        );
        assertEquals(16, second.rowsWritten());
        assertEquals(16, projectionCount());
        ProjectionSummaryPageView afterRebuild = service.summary(
                platformId,
                DAY_ONE,
                DAY_TWO,
                "ORDER",
                "ORDER_CREATED_COUNT",
                villageOneId,
                1,
                20
        );
        assertSeriesValue(afterRebuild, "ORDER_CREATED_COUNT",
                "VILLAGE", villageOneId, "3");
        assertEquals(2, count("""
                SELECT COUNT(*) FROM audit_event
                WHERE action_code = 'REBUILD_ANALYTICS_PROJECTION'
                """));
    }

    @Test
    void projectionQueriesAndRebuildEnforcePermissionsAndVillageScope()
            throws Exception {
        service.rebuild(platformId, DAY_ONE, DAY_TWO);

        assertEquals(7, service.definitions(managerOneId, null).size());
        assertEquals(3, service.definitions(gacAdminId, null).size());
        BusinessException regularDefinitions = assertThrows(
                BusinessException.class,
                () -> service.definitions(regularUserId, null)
        );
        assertEquals(ErrorCode.FORBIDDEN,
                regularDefinitions.errorCode());

        assertEquals(7, service.summary(
                managerOneId,
                DAY_ONE,
                DAY_TWO,
                null,
                null,
                null,
                1,
                100
        ).total());
        assertEquals(4, service.summary(
                managerTwoId,
                DAY_ONE,
                DAY_TWO,
                null,
                null,
                null,
                1,
                100
        ).total());
        ProjectionSummaryPageView gac = service.summary(
                gacAdminId,
                DAY_ONE,
                DAY_TWO,
                null,
                null,
                null,
                1,
                100
        );
        assertEquals(3, gac.total());
        assertTrue(gac.items().stream().allMatch(item ->
                "GAC".equals(item.scopeType())));

        BusinessException crossVillage = assertThrows(
                BusinessException.class,
                () -> service.summary(
                        managerOneId,
                        DAY_ONE,
                        DAY_TWO,
                        null,
                        null,
                        villageTwoId,
                        1,
                        20
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, crossVillage.errorCode());
        BusinessException managerRebuild = assertThrows(
                BusinessException.class,
                () -> service.rebuild(
                        managerOneId,
                        DAY_ONE,
                        DAY_TWO
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, managerRebuild.errorCode());
        BusinessException gacRebuild = assertThrows(
                BusinessException.class,
                () -> service.rebuild(gacAdminId, DAY_ONE, DAY_TWO)
        );
        assertEquals(ErrorCode.FORBIDDEN, gacRebuild.errorCode());
        BusinessException invalidRange = assertThrows(
                BusinessException.class,
                () -> service.summary(
                        platformId,
                        DAY_TWO,
                        DAY_ONE,
                        null,
                        null,
                        null,
                        1,
                        20
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, invalidRange.errorCode());
        BusinessException unknownMetric = assertThrows(
                BusinessException.class,
                () -> service.summary(
                        platformId,
                        DAY_ONE,
                        DAY_TWO,
                        null,
                        "UNKNOWN_METRIC",
                        null,
                        1,
                        20
                )
        );
        assertEquals(ErrorCode.NOT_FOUND, unknownMetric.errorCode());

        String managerToken = token(managerOneId);
        String platformToken = token(platformId);
        String query = "/api/v1/admin/analytics/projection-summary"
                + "?fromDate=2026-12-20&toDateExclusive=2026-12-21";
        mockMvc.perform(get(query))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(query)
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(7));
        mockMvc.perform(get(query + "&villageId=" + villageTwoId)
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/analytics/rebuild")
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType("application/json")
                        .content("""
                                {
                                  "fromDate": "2026-12-20",
                                  "toDateExclusive": "2026-12-21"
                                }
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/analytics/rebuild")
                        .header("Authorization", "Bearer " + platformToken)
                        .contentType("application/json")
                        .content("""
                                {
                                  "fromDate": "2026-12-20",
                                  "toDateExclusive": "2026-12-21"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rowsWritten").value(16));
        assertFalse(gac.items().isEmpty());
    }

    private void seedSourceFacts() {
        LocalDateTime morning = DAY_ONE.atTime(10, 0);
        LocalDateTime afternoon = DAY_ONE.atTime(11, 0);
        insertOrder(villageOneId, "ORD-ANALYTICS-1", "100.00", morning);
        insertOrder(villageOneId, "ORD-ANALYTICS-2", "50.00", afternoon);
        insertOrder(villageTwoId, "ORD-ANALYTICS-3", "80.00", morning);
        insertPayment(
                "PLAN-ANALYTICS-1",
                "ORD-ANALYTICS-1",
                villageOneId,
                "100.00",
                "TXN-ANALYTICS-1",
                morning
        );
        insertPayment(
                "PLAN-ANALYTICS-2",
                "ORD-ANALYTICS-3",
                villageTwoId,
                "80.00",
                "TXN-ANALYTICS-2",
                afternoon
        );
        jdbcTemplate.update("""
                INSERT INTO shipment_package(
                    package_no, order_no, carrier_code, tracking_no,
                    status, created_at, updated_at
                ) VALUES (
                    'PKG-ANALYTICS-1', 'ORD-ANALYTICS-1', 'SF',
                    'SF-ANALYTICS-1', 'CREATED', ?, ?
                )
                """, morning, morning);
        insertAutomobileView("AUMV-1", DAY_ONE.atTime(8, 0));
        insertAutomobileView("AUMV-2", DAY_ONE.atTime(9, 0));
        insertAutomobileRecord(morning);
        insertTestDrive("ATD-REQUESTED", "REQUESTED", morning);
        insertTestDrive("ATD-CANCELLED", "CANCELLED", morning);
        insertMessage("MSG-ANALYTICS-1", morning);
        insertMessage("MSG-ANALYTICS-2", afternoon);
        insertAnnouncement("ANN-ANALYTICS-1", morning);
        insertShareFacts(morning);
    }

    private void insertOrder(
            long villageId,
            String orderNo,
            String payAmount,
            LocalDateTime createdAt
    ) {
        jdbcTemplate.update("""
                INSERT INTO sales_order(
                    order_no, user_id, village_id, total_amount, freight_amount,
                    pay_amount, order_status, payment_status, delivery_status,
                    receiver_name, receiver_mobile, receiver_address,
                    buyer_remark, idempotency_key, created_at, updated_at
                ) VALUES (
                    ?, ?, ?, ?, 0, ?, 'PENDING_PAYMENT', 'UNPAID',
                    'NOT_SHIPPED', '统计买家', '13800000001',
                    '广东省梅州市平远县', NULL, ?, ?, ?
                )
                """,
                orderNo,
                buyerId,
                villageId,
                new BigDecimal(payAmount),
                new BigDecimal(payAmount),
                orderNo,
                createdAt,
                createdAt
        );
    }

    private void insertPayment(
            String planNo,
            String orderNo,
            long villageId,
            String amount,
            String transactionNo,
            LocalDateTime paidAt
    ) {
        jdbcTemplate.update("""
                INSERT INTO payment_plan(
                    payment_plan_no, order_no, user_id, village_id,
                    amount, channel, status, idempotency_key, created_at
                ) VALUES (
                    ?, ?, ?, ?, ?, 'WECHAT_SANDBOX', 'PAID', ?, ?
                )
                """,
                planNo,
                orderNo,
                buyerId,
                villageId,
                new BigDecimal(amount),
                planNo,
                paidAt
        );
        jdbcTemplate.update("""
                INSERT INTO payment_transaction(
                    transaction_no, payment_plan_no, amount, status,
                    paid_at, created_at, updated_at
                ) VALUES (?, ?, ?, 'SUCCESS', ?, ?, ?)
                """,
                transactionNo,
                planNo,
                new BigDecimal(amount),
                paidAt,
                paidAt,
                paidAt
        );
    }

    private void insertAutomobileView(String snapshotNo, LocalDateTime viewedAt) {
        jdbcTemplate.update("""
                INSERT INTO automobile_model_view(
                    model_id, model_no_snapshot, viewed_at
                ) VALUES (1, ?, ?)
                """, snapshotNo, viewedAt);
    }

    private void insertAutomobileRecord(LocalDateTime createdAt) {
        jdbcTemplate.update("""
                INSERT INTO automobile_consultation(
                    consultation_no, lead_id, user_id, model_id,
                    model_name_snapshot, brand_name_snapshot, contact_name,
                    mobile_encrypted, mobile_hash, mobile_last4, content,
                    created_at
                ) VALUES (
                    'ACN-ANALYTICS-1', 1, ?, 1, '车型', '广汽',
                    '统计联系人', ?, ?, '0001', '咨询', ?
                )
                """,
                buyerId,
                new byte[]{1},
                "a".repeat(64),
                createdAt
        );
    }

    private void insertTestDrive(
            String testDriveNo,
            String status,
            LocalDateTime createdAt
    ) {
        jdbcTemplate.update("""
                INSERT INTO automobile_test_drive(
                    test_drive_no, lead_id, user_id, model_id,
                    model_name_snapshot, brand_name_snapshot, contact_name,
                    mobile_encrypted, mobile_hash, mobile_last4,
                    preferred_time_slot, status, created_at
                ) VALUES (
                    ?, 1, ?, 1, '车型', '广汽', '统计联系人',
                    ?, ?, '0001', '工作日下午', ?, ?
                )
                """,
                testDriveNo,
                buyerId,
                new byte[]{1},
                "b".repeat(64),
                status,
                createdAt
        );
    }

    private void insertMessage(String messageNo, LocalDateTime createdAt) {
        jdbcTemplate.update("""
                INSERT INTO user_message(
                    message_no, user_id, message_type, business_type,
                    business_no, title, content, status, created_at
                ) VALUES (
                    ?, ?, 'BUSINESS', 'ORDER', ?, '统计消息',
                    '统计投影事实', 'UNREAD', ?
                )
                """,
                messageNo,
                buyerId,
                messageNo,
                createdAt
        );
    }

    private void insertAnnouncement(
            String announcementNo,
            LocalDateTime publishedAt
    ) {
        jdbcTemplate.update("""
                INSERT INTO announcement(
                    announcement_no, title, content, publisher_type,
                    publisher_name, target_scope, status, created_by,
                    updated_by, published_at, created_at, updated_at
                ) VALUES (
                    ?, '统计公告', '公告正文', 'PLATFORM', '云上东石平台',
                    'PLATFORM', 'PUBLISHED', ?, ?, ?, ?, ?
                )
                """,
                announcementNo,
                platformId,
                platformId,
                publishedAt,
                publishedAt,
                publishedAt
        );
    }

    private void insertShareFacts(LocalDateTime occurredAt) {
        jdbcTemplate.update("""
                INSERT INTO share_link(
                    share_code, sharer_user_id, target_type, target_id,
                    target_no, target_name, village_id, source, status,
                    created_at, updated_at
                ) VALUES (
                    'SHR-ANALYTICS-1', ?, 'PRODUCT', 1, 'PRD-ANALYTICS-1',
                    '分享商品', ?, 'PRODUCT_DETAIL', 'ACTIVE', ?, ?
                )
                """,
                buyerId,
                villageOneId,
                occurredAt,
                occurredAt
        );
        Long linkId = jdbcTemplate.queryForObject("""
                SELECT id FROM share_link WHERE share_code = 'SHR-ANALYTICS-1'
                """, Long.class);
        for (int index = 1; index <= 2; index++) {
            jdbcTemplate.update("""
                    INSERT INTO share_visit(
                        visit_no, share_link_id, share_code,
                        visitor_user_id, visited_at
                    ) VALUES (?, ?, 'SHR-ANALYTICS-1', ?, ?)
                    """,
                    "SHV-ANALYTICS-" + index,
                    linkId,
                    buyerId,
                    occurredAt
            );
        }
        jdbcTemplate.update("""
                INSERT INTO share_order_attribution(
                    attribution_no, share_link_id, share_code,
                    sharer_user_id, order_no, order_user_id, village_id,
                    target_type, target_id, target_no, source, attributed_at
                ) VALUES (
                    'SHA-ANALYTICS-1', ?, 'SHR-ANALYTICS-1', ?,
                    'ORD-ANALYTICS-1', ?, ?, 'PRODUCT', 1,
                    'PRD-ANALYTICS-1', 'PRODUCT_DETAIL', ?
                )
                """,
                linkId,
                buyerId,
                buyerId,
                villageOneId,
                occurredAt
        );
    }

    private void assertSeriesValue(
            ProjectionSummaryPageView summary,
            String metricCode,
            String scopeType,
            long scopeId,
            String expected
    ) {
        ProjectionSeriesView item = summary.items().stream()
                .filter(series -> metricCode.equals(series.metricCode())
                        && scopeType.equals(series.scopeType())
                        && series.scopeId() == scopeId)
                .findFirst()
                .orElseThrow();
        assertAmount(expected, item.metricValue());
    }

    private void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    private long projectionCount() {
        return count("SELECT COUNT(*) FROM analytics_projection");
    }

    private String token(long userId) {
        return adminAuthService.createConsumerSession(userId)
                .accessToken();
    }

    private void cleanBusinessTables() {
        jdbcTemplate.update("DELETE FROM analytics_projection");
        jdbcTemplate.update("DELETE FROM share_order_attribution");
        jdbcTemplate.update("DELETE FROM share_visit");
        jdbcTemplate.update("DELETE FROM share_link");
        jdbcTemplate.update("DELETE FROM announcement_read");
        jdbcTemplate.update("DELETE FROM subscription_message_delivery");
        jdbcTemplate.update("DELETE FROM user_message");
        jdbcTemplate.update("DELETE FROM announcement");
        jdbcTemplate.update("DELETE FROM automobile_lead_follow_up");
        jdbcTemplate.update("DELETE FROM automobile_test_drive");
        jdbcTemplate.update("DELETE FROM automobile_consultation");
        jdbcTemplate.update("DELETE FROM automobile_lead");
        jdbcTemplate.update("DELETE FROM automobile_model_view");
        jdbcTemplate.update("DELETE FROM shipment_package");
        jdbcTemplate.update("DELETE FROM payment_transaction");
        jdbcTemplate.update("DELETE FROM payment_plan");
        jdbcTemplate.update("DELETE FROM sales_order_item");
        jdbcTemplate.update("DELETE FROM sales_order");
        jdbcTemplate.update("DELETE FROM audit_event");
        jdbcTemplate.update("DELETE FROM village_manager_assignment");
        jdbcTemplate.update("DELETE FROM org_data_scope");
        jdbcTemplate.update("DELETE FROM org_user_role");
        jdbcTemplate.update("""
                DELETE FROM org_role_permission
                WHERE role_id IN (
                    SELECT id FROM org_role
                    WHERE role_code LIKE 'TEST_ANALYTICS_%'
                )
                """);
        jdbcTemplate.update("""
                DELETE FROM org_role
                WHERE role_code LIKE 'TEST_ANALYTICS_%'
                """);
        jdbcTemplate.update("DELETE FROM identity_session");
        jdbcTemplate.update("DELETE FROM identity_user_address");
        jdbcTemplate.update("DELETE FROM identity_user_profile");
        jdbcTemplate.update("DELETE FROM identity_external_account");
        jdbcTemplate.update("DELETE FROM identity_password_credential");
        jdbcTemplate.update("DELETE FROM identity_user");
        jdbcTemplate.update("DELETE FROM village");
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

    private long insertVillage(String code, String name) {
        jdbcTemplate.update("""
                INSERT INTO village(village_code, village_name, status)
                VALUES (?, ?, 'ENABLED')
                """, code, name);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM village WHERE village_code = ?",
                Long.class,
                code
        );
    }

    private void grantPlatformRole(long userId) {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES ('TEST_ANALYTICS_PLATFORM', '统计测试平台角色', 'ACTIVE')
                """);
        Long roleId = jdbcTemplate.queryForObject("""
                SELECT id FROM org_role
                WHERE role_code = 'TEST_ANALYTICS_PLATFORM'
                """, Long.class);
        jdbcTemplate.update("""
                INSERT INTO org_role_permission(role_id, permission_id)
                SELECT ?, id FROM org_permission
                WHERE permission_code IN (
                    'analytics:read',
                    'analytics:automobile:read',
                    'analytics:rebuild'
                )
                """, roleId);
        LocalDateTime effectiveFrom =
                LocalDateTime.now(ZoneOffset.UTC).minusDays(1);
        assignRole(userId, "TEST_ANALYTICS_PLATFORM");
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type,
                    permission_code, effect, effective_from
                ) VALUES (
                    'USER', ?, 'PLATFORM', NULL, 'ALLOW', ?
                )
                """, userId, effectiveFrom);
    }

    private void grantVillageManager(long userId, long villageId) {
        assignRole(userId, "VILLAGE_MANAGER");
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type,
                    target_village_id, permission_code, effect,
                    effective_from
                ) VALUES (
                    'USER', ?, 'VILLAGE', ?, NULL, 'ALLOW', ?
                )
                """,
                userId,
                villageId,
                LocalDateTime.now(ZoneOffset.UTC).minusDays(1)
        );
    }

    private void assignRole(long userId, String roleCode) {
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = ?",
                Long.class,
                roleCode
        );
        jdbcTemplate.update("""
                INSERT INTO org_user_role(
                    user_id, role_id, granted_by, effective_from, status
                ) VALUES (?, ?, ?, ?, 'ACTIVE')
                """,
                userId,
                roleId,
                userId,
                LocalDateTime.now(ZoneOffset.UTC).minusDays(1)
        );
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }
}
