package com.yunshangdongshi.api;

import com.jayway.jsonpath.JsonPath;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.AdminAuthService;
import com.yunshangdongshi.order.application.CartService;
import com.yunshangdongshi.order.application.OrderContact;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.system.application.ShareService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
                "spring.datasource.url=jdbc:h2:mem:share_p5;MODE=MySQL;DB_CLOSE_DELAY=-1",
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
class ShareAttributionIntegrationTest {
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
    private ShareService shareService;

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderService orderService;

    private MockMvc mockMvc;
    private long platformAdminId;
    private long sharerId;
    private long buyerId;
    private long villageOneId;
    private long villageTwoId;
    private long managerOneId;
    private long managerTwoId;
    private long productOneId;
    private long productTwoId;
    private long productOtherId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity(springSecurityFilterChain))
                .build();
        cleanBusinessTables();
        villageOneId = insertVillage("V-SHARE-1", "东石村");
        villageTwoId = insertVillage("V-SHARE-2", "西石村");
        platformAdminId = insertUser("USR-SHARE-PLATFORM");
        sharerId = insertUser("USR-SHARE-SHARER");
        buyerId = insertUser("USR-SHARE-BUYER");
        managerOneId = insertUser("USR-SHARE-MANAGER-1");
        managerTwoId = insertUser("USR-SHARE-MANAGER-2");
        grantPlatformAdmin(platformAdminId);
        grantVillageManager(managerOneId, villageOneId);
        grantVillageManager(managerTwoId, villageTwoId);
        productOneId = insertProduct(
                villageOneId,
                "PRD-SHARE-ONE",
                "平远脐橙",
                "10.00",
                "ON_SALE"
        );
        productTwoId = insertProduct(
                villageTwoId,
                "PRD-SHARE-TWO",
                "西石大米",
                "8.00",
                "ON_SALE"
        );
        productOtherId = insertProduct(
                villageOneId,
                "PRD-SHARE-OTHER",
                "东石米粉",
                "6.00",
                "ON_SALE"
        );
        insertStock(villageOneId, productOneId, 20);
        insertStock(villageTwoId, productTwoId, 20);
        insertStock(villageOneId, productOtherId, 20);
        configureFreight();
    }

    @Test
    void httpShareFlowKeepsVisitsSeparateFromRealOrderAttribution()
            throws Exception {
        String createBody = """
                {
                  "targetType": "PRODUCT",
                  "targetId": %d,
                  "source": "PRODUCT_DETAIL"
                }
                """.formatted(productOneId);
        mockMvc.perform(post("/api/v1/shares")
                        .contentType("application/json")
                        .content(createBody))
                .andExpect(status().isUnauthorized());

        String sharerToken = token(sharerId);
        String buyerToken = token(buyerId);
        String platformToken = token(platformAdminId);
        String body = mockMvc.perform(post("/api/v1/shares")
                        .header("Authorization", "Bearer " + sharerToken)
                        .contentType("application/json")
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.targetType").value("PRODUCT"))
                .andExpect(jsonPath("$.data.targetNo").value("PRD-SHARE-ONE"))
                .andExpect(jsonPath("$.data.targetName").value("平远脐橙"))
                .andExpect(jsonPath("$.data.source").value("PRODUCT_DETAIL"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString();
        String shareCode = JsonPath.read(body, "$.data.shareCode");

        ShareService.PublicShareView second = shareService.create(
                sharerId,
                "PRODUCT",
                productOneId,
                "REPEAT_SHARE"
        );
        assertNotEquals(shareCode, second.shareCode());
        assertUniqueShareCodeRejected(shareCode, "PRD-SHARE-ONE");

        mockMvc.perform(get("/api/v1/shares/{shareCode}", shareCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.targetId").value(productOneId))
                .andExpect(jsonPath("$.data.villageId").value(villageOneId));

        mockMvc.perform(post(
                                "/api/v1/shares/{shareCode}/visits",
                                shareCode
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.visitNo").isNotEmpty());
        mockMvc.perform(post(
                                "/api/v1/shares/{shareCode}/visits",
                                shareCode
                        )
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.visitorUserId").value(buyerId));

        mockMvc.perform(get("/api/v1/admin/shares/{shareCode}", shareCode)
                        .header("Authorization", "Bearer " + platformToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.share.visitCount").value(2))
                .andExpect(jsonPath("$.data.share.attributionCount").value(0))
                .andExpect(jsonPath("$.data.attributions.length()").value(0));

        cartService.add(buyerId, villageOneId, productOneId, 1);
        OrderRecord order = orderService.create(
                buyerId,
                villageOneId,
                "share-order-1",
                null,
                buyerContact(),
                "分享订单",
                shareCode
        );
        assertEquals(1, count("""
                SELECT COUNT(*) FROM share_order_attribution
                WHERE order_no = ? AND share_code = ? AND source = 'PRODUCT_DETAIL'
                """, order.getOrderNo(), shareCode));

        OrderRecord replay = orderService.create(
                buyerId,
                villageOneId,
                "share-order-1",
                null,
                buyerContact(),
                "分享订单",
                second.shareCode()
        );
        assertEquals(order.getOrderNo(), replay.getOrderNo());
        assertEquals(1, count("""
                SELECT COUNT(*) FROM share_order_attribution
                WHERE order_no = ? AND share_code = ?
                """, order.getOrderNo(), shareCode));
        assertEquals(0, count("""
                SELECT COUNT(*) FROM share_order_attribution
                WHERE order_no = ? AND share_code = ?
                """, order.getOrderNo(), second.shareCode()));

        mockMvc.perform(get("/api/v1/admin/shares/{shareCode}", shareCode)
                        .header("Authorization", "Bearer " + platformToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.share.visitCount").value(2))
                .andExpect(jsonPath("$.data.share.attributionCount").value(1))
                .andExpect(jsonPath("$.data.attributions[0].orderNo")
                        .value(order.getOrderNo()));
    }

    @Test
    void attributionRejectsInvalidMismatchedOrStoppedSourcesWithoutLeavingOrders() {
        ShareService.PublicShareView shareOne = shareService.create(
                sharerId,
                "PRODUCT",
                productOneId,
                "PRODUCT_DETAIL"
        );
        ShareService.PublicShareView shareTwo = shareService.create(
                sharerId,
                "PRODUCT",
                productOneId,
                "CAMPAIGN_SOURCE"
        );
        cartService.add(buyerId, villageOneId, productOneId, 1);
        OrderRecord order = orderService.create(
                buyerId,
                villageOneId,
                "share-attribution-source",
                null,
                buyerContact(),
                null,
                shareOne.shareCode()
        );

        ShareService.ShareAttributionResult repeated =
                shareService.attributeOrder(
                        new ShareService.OrderAttributionCommand(
                                order.getOrderNo(),
                                buyerId,
                                villageOneId,
                                shareTwo.shareCode(),
                                java.util.List.of(productOneId)
                        )
                );
        assertFalse(repeated.created());
        assertEquals(
                shareOne.shareCode(),
                repeated.attribution().shareCode()
        );
        assertEquals(1, count("""
                SELECT COUNT(*) FROM share_order_attribution
                WHERE order_no = ? AND share_code = ?
                """, order.getOrderNo(), shareOne.shareCode()));

        cartService.add(buyerId, villageOneId, productOtherId, 1);
        BusinessException mismatch = assertThrows(
                BusinessException.class,
                () -> orderService.create(
                        buyerId,
                        villageOneId,
                        "share-order-mismatch",
                        null,
                        buyerContact(),
                        null,
                        shareOne.shareCode()
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, mismatch.errorCode());
        assertEquals(1, count("SELECT COUNT(*) FROM sales_order"));
        assertEquals(20, scalarInt("""
                SELECT available_quantity FROM inventory_stock
                WHERE product_id = ?
                """, productOtherId));
        assertEquals(1, count("""
                SELECT COUNT(*) FROM shopping_cart_item
                WHERE user_id = ? AND product_id = ? AND selected = 1
                """, buyerId, productOtherId));

        cartService.add(buyerId, villageOneId, productOneId, 1);
        BusinessException invalid = assertThrows(
                BusinessException.class,
                () -> orderService.create(
                        buyerId,
                        villageOneId,
                        "share-order-invalid",
                        null,
                        buyerContact(),
                        null,
                        "SHR-NOT-EXISTING"
                )
        );
        assertEquals(ErrorCode.NOT_FOUND, invalid.errorCode());
        assertEquals(1, count("SELECT COUNT(*) FROM sales_order"));
        assertEquals(19, scalarInt("""
                SELECT available_quantity FROM inventory_stock
                WHERE product_id = ?
                """, productOneId));

        shareService.disable(sharerId, shareOne.shareCode());
        BusinessException disabled = assertThrows(
                BusinessException.class,
                () -> orderService.create(
                        buyerId,
                        villageOneId,
                        "share-order-disabled",
                        null,
                        buyerContact(),
                        null,
                        shareOne.shareCode()
                )
        );
        assertEquals(ErrorCode.CONFLICT, disabled.errorCode());
        assertEquals(1, count("SELECT COUNT(*) FROM sales_order"));
        assertEquals(19, scalarInt("""
                SELECT available_quantity FROM inventory_stock
                WHERE product_id = ?
                """, productOneId));
        assertEquals(0, count("""
                SELECT COUNT(*) FROM sales_order
                WHERE idempotency_key IN (
                    'share-order-invalid',
                    'share-order-disabled'
                )
                """));
    }

    @Test
    void adminQueriesEnforceVillageScopeAndDisabledOrUnavailableTargets()
            throws Exception {
        ShareService.PublicShareView shareOne = shareService.create(
                sharerId,
                "PRODUCT",
                productOneId,
                "PRODUCT_DETAIL"
        );
        ShareService.PublicShareView shareTwo = shareService.create(
                sharerId,
                "PRODUCT",
                productTwoId,
                "PRODUCT_DETAIL"
        );

        assertEquals(2, shareService.listAdmin(
                platformAdminId, null, null, null, null, 1, 20
        ).total());
        assertEquals(1, shareService.listAdmin(
                managerOneId, null, null, null, null, 1, 20
        ).total());
        assertEquals(shareOne.shareCode(), shareService.listAdmin(
                managerOneId, null, null, null, null, 1, 20
        ).items().get(0).shareCode());
        assertEquals(1, shareService.listAdmin(
                managerTwoId, null, null, null, null, 1, 20
        ).total());

        BusinessException crossRead = assertThrows(
                BusinessException.class,
                () -> shareService.getAdmin(
                        managerTwoId,
                        shareOne.shareCode()
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, crossRead.errorCode());
        BusinessException crossFilter = assertThrows(
                BusinessException.class,
                () -> shareService.listAdmin(
                        managerTwoId,
                        null,
                        null,
                        villageOneId,
                        null,
                        1,
                        20
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, crossFilter.errorCode());

        String managerOneToken = token(managerOneId);
        String managerTwoToken = token(managerTwoId);
        mockMvc.perform(get("/api/v1/admin/shares"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/shares")
                        .header("Authorization", "Bearer " + managerOneToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].shareCode")
                        .value(shareOne.shareCode()));
        mockMvc.perform(get(
                                "/api/v1/admin/shares/{shareCode}",
                                shareTwo.shareCode()
                        )
                        .header("Authorization", "Bearer " + managerOneToken))
                .andExpect(status().isForbidden());

        BusinessException foreignDisable = assertThrows(
                BusinessException.class,
                () -> shareService.disable(
                        buyerId,
                        shareOne.shareCode()
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, foreignDisable.errorCode());
        ShareService.ShareStatusView disabled =
                shareService.disable(sharerId, shareOne.shareCode());
        assertEquals("DISABLED", disabled.status());
        assertEquals("DISABLED", shareService.disable(
                sharerId, shareOne.shareCode()
        ).status());

        BusinessException disabledPublic = assertThrows(
                BusinessException.class,
                () -> shareService.getPublic(shareOne.shareCode())
        );
        assertEquals(ErrorCode.CONFLICT, disabledPublic.errorCode());
        BusinessException disabledVisit = assertThrows(
                BusinessException.class,
                () -> shareService.recordVisit(
                        shareOne.shareCode(),
                        buyerId
                )
        );
        assertEquals(ErrorCode.CONFLICT, disabledVisit.errorCode());
        BusinessException missing = assertThrows(
                BusinessException.class,
                () -> shareService.getPublic("SHR-MISSING")
        );
        assertEquals(ErrorCode.NOT_FOUND, missing.errorCode());

        ShareService.PublicShareView unavailable =
                shareService.create(
                        sharerId,
                        "PRODUCT",
                        productOneId,
                        "PRODUCT_DETAIL"
                );
        jdbcTemplate.update(
                "UPDATE product SET status = 'DRAFT' WHERE id = ?",
                productOneId
        );
        BusinessException hidden = assertThrows(
                BusinessException.class,
                () -> shareService.getPublic(unavailable.shareCode())
        );
        assertEquals(ErrorCode.NOT_FOUND, hidden.errorCode());
        BusinessException visitHidden = assertThrows(
                BusinessException.class,
                () -> shareService.recordVisit(
                        unavailable.shareCode(),
                        null
                )
        );
        assertEquals(ErrorCode.NOT_FOUND, visitHidden.errorCode());
        BusinessException createHidden = assertThrows(
                BusinessException.class,
                () -> shareService.create(
                        sharerId,
                        "PRODUCT",
                        productOneId,
                        "PRODUCT_DETAIL"
                )
        );
        assertEquals(ErrorCode.NOT_FOUND, createHidden.errorCode());

        mockMvc.perform(get("/api/v1/admin/shares")
                        .header("Authorization", "Bearer " + managerTwoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].shareCode")
                        .value(shareTwo.shareCode()));
    }

    private void assertUniqueShareCodeRejected(
            String shareCode,
            String targetNo
    ) {
        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update("""
                        INSERT INTO share_link(
                            share_code, sharer_user_id, target_type, target_id,
                            target_no, target_name, village_id, source, status,
                            created_at, updated_at
                        ) VALUES (
                            ?, ?, 'PRODUCT', ?, ?, '重复分享', ?, 'TEST',
                            'ACTIVE', ?, ?
                        )
                        """,
                        shareCode,
                        sharerId,
                        productOneId,
                        targetNo,
                        villageOneId,
                        LocalDateTime.now(ZoneOffset.UTC),
                        LocalDateTime.now(ZoneOffset.UTC)
                )
        );
    }

    private String token(long userId) {
        return adminAuthService.createConsumerSession(userId)
                .accessToken();
    }

    private OrderContact buyerContact() {
        return new OrderContact(
                "分享买家",
                "13800000001",
                "广东省",
                "梅州市",
                "平远县",
                "东石镇1号"
        );
    }

    private void cleanBusinessTables() {
        jdbcTemplate.update("DELETE FROM share_order_attribution");
        jdbcTemplate.update("DELETE FROM share_visit");
        jdbcTemplate.update("DELETE FROM share_link");
        jdbcTemplate.update("DELETE FROM subscription_message_delivery");
        jdbcTemplate.update("DELETE FROM user_message");
        jdbcTemplate.update("DELETE FROM async_task_attempt");
        jdbcTemplate.update("DELETE FROM async_task");
        jdbcTemplate.update("DELETE FROM order_address_change");
        jdbcTemplate.update("DELETE FROM order_cancellation_request");
        jdbcTemplate.update("DELETE FROM order_status_history");
        jdbcTemplate.update("DELETE FROM sales_order_item");
        jdbcTemplate.update("DELETE FROM sales_order");
        jdbcTemplate.update("DELETE FROM shopping_cart_item");
        jdbcTemplate.update("DELETE FROM idempotency_record");
        jdbcTemplate.update("DELETE FROM inventory_ledger");
        jdbcTemplate.update("DELETE FROM inventory_reservation");
        jdbcTemplate.update("DELETE FROM inventory_stock");
        jdbcTemplate.update("DELETE FROM product_media");
        jdbcTemplate.update("DELETE FROM product_favorite");
        jdbcTemplate.update("DELETE FROM product");
        jdbcTemplate.update("DELETE FROM sys_config");
        jdbcTemplate.update("DELETE FROM village_manager_assignment");
        jdbcTemplate.update("DELETE FROM org_data_scope");
        jdbcTemplate.update("DELETE FROM org_user_role");
        jdbcTemplate.update("""
                DELETE FROM org_role_permission
                WHERE role_id IN (
                    SELECT id FROM org_role
                    WHERE role_code LIKE 'TEST_SHARE_%'
                )
                """);
        jdbcTemplate.update("""
                DELETE FROM org_role
                WHERE role_code LIKE 'TEST_SHARE_%'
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

    private long insertProduct(
            long villageId,
            String productNo,
            String name,
            String price,
            String status
    ) {
        Long categoryId = jdbcTemplate.queryForObject(
                "SELECT id FROM product_category WHERE category_code = 'AGRI'",
                Long.class
        );
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        jdbcTemplate.update("""
                INSERT INTO product(
                    product_no, village_id, category_id, name, origin,
                    sale_price, unit, stock_quantity, status, created_by,
                    created_at, updated_at
                ) VALUES (
                    ?, ?, ?, ?, '广东省梅州市平远县', ?, '件', 20,
                    ?, ?, ?, ?
                )
                """,
                productNo,
                villageId,
                categoryId,
                name,
                new java.math.BigDecimal(price),
                status,
                platformAdminId,
                now,
                now
        );
        return jdbcTemplate.queryForObject(
                "SELECT id FROM product WHERE product_no = ?",
                Long.class,
                productNo
        );
    }

    private void insertStock(
            long villageId,
            long productId,
            int available
    ) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        jdbcTemplate.update("""
                INSERT INTO inventory_stock(
                    village_id, product_id, available_quantity,
                    reserved_quantity, sold_quantity, version,
                    created_at, updated_at
                ) VALUES (?, ?, ?, 0, 0, 0, ?, ?)
                """, villageId, productId, available, now, now);
    }

    private void configureFreight() {
        jdbcTemplate.update("""
                INSERT INTO sys_config(
                    scope_type, scope_id, config_key, config_type,
                    config_value, version, status, updated_by
                ) VALUES (
                    'PLATFORM', 0, 'freight.flat_amount', 'NUMBER',
                    '6.00', 1, 'ACTIVE', ?
                )
                """, platformAdminId);
        jdbcTemplate.update("""
                INSERT INTO sys_config(
                    scope_type, scope_id, config_key, config_type,
                    config_value, version, status, updated_by
                ) VALUES (
                    'PLATFORM', 0, 'freight.delivery_scope', 'JSON',
                    ?, 1, 'ACTIVE', ?
                )
                """,
                "[{\"province\":\"广东省\",\"city\":\"梅州市\",\"district\":\"平远县\"}]",
                platformAdminId
        );
    }

    private void grantPlatformAdmin(long userId) {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES ('TEST_SHARE_PLATFORM', '分享测试平台角色', 'ACTIVE')
                """);
        Long roleId = jdbcTemplate.queryForObject("""
                SELECT id FROM org_role
                WHERE role_code = 'TEST_SHARE_PLATFORM'
                """, Long.class);
        jdbcTemplate.update("""
                INSERT INTO org_role_permission(role_id, permission_id)
                SELECT ?, id FROM org_permission
                """, roleId);
        LocalDateTime effectiveFrom =
                LocalDateTime.now(ZoneOffset.UTC).minusDays(1);
        jdbcTemplate.update("""
                INSERT INTO org_user_role(
                    user_id, role_id, granted_by, effective_from, status
                ) VALUES (?, ?, ?, ?, 'ACTIVE')
                """, userId, roleId, userId, effectiveFrom);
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
        Long roleId = jdbcTemplate.queryForObject("""
                SELECT id FROM org_role WHERE role_code = 'VILLAGE_MANAGER'
                """, Long.class);
        LocalDateTime effectiveFrom =
                LocalDateTime.now(ZoneOffset.UTC).minusDays(1);
        jdbcTemplate.update("""
                INSERT INTO org_user_role(
                    user_id, role_id, granted_by, effective_from, status
                ) VALUES (?, ?, ?, ?, 'ACTIVE')
                """, userId, roleId, userId, effectiveFrom);
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type,
                    target_village_id, permission_code, effect,
                    effective_from
                ) VALUES (
                    'USER', ?, 'VILLAGE', ?, NULL, 'ALLOW', ?
                )
                """, userId, villageId, effectiveFrom);
    }

    private int scalarInt(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }
}
