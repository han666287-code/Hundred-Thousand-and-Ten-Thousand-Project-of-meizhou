package com.yunshangdongshi.api;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.inventory.application.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:inventory_p3;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=filesystem:../../../database/migrations",
        "app.security.jwt.secret=0123456789abcdef0123456789abcdef",
        "app.security.jwt.issuer=test",
        "app.security.jwt.access-token-ttl=PT15M",
        "app.security.jwt.refresh-token-ttl=P7D",
        "app.security.phone.encryption-key-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.security.phone.hmac-key=0123456789abcdef0123456789abcdef"
})
class InventoryIntegrationTest {
    private static final long VILLAGE_ONE = 101L;
    private static final long VILLAGE_TWO = 102L;
    private static final long PRODUCT_ID = 9001L;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long operatorId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM inventory_ledger");
        jdbcTemplate.update("DELETE FROM inventory_reservation");
        jdbcTemplate.update("DELETE FROM inventory_stock");
        jdbcTemplate.update("DELETE FROM org_data_scope");
        jdbcTemplate.update("DELETE FROM org_user_role");
        jdbcTemplate.update("""
                DELETE FROM org_role_permission
                WHERE role_id IN (
                    SELECT id FROM org_role WHERE role_code <> 'VILLAGE_MANAGER'
                )
                """);
        jdbcTemplate.update(
                "DELETE FROM org_role WHERE role_code <> 'VILLAGE_MANAGER'"
        );
        jdbcTemplate.update("DELETE FROM identity_user");
        operatorId = insertUser("USR-INV-OP");
        grantPlatform(operatorId);
    }

    @Test
    void adjustRejectsNegativeStockAndWritesLedger() {
        inventoryService.adjust(operatorId, VILLAGE_ONE, PRODUCT_ID, 10, 2, "初始入库");
        assertEquals(10, stock("available_quantity"));
        assertEquals(1, count("SELECT COUNT(*) FROM inventory_ledger WHERE product_id = ?", PRODUCT_ID));

        BusinessException error = assertThrows(BusinessException.class,
                () -> inventoryService.adjust(operatorId, VILLAGE_ONE, PRODUCT_ID, -11, 2, "超扣"));
        assertEquals(ErrorCode.CONFLICT, error.errorCode());
        assertEquals(10, stock("available_quantity"));
        assertEquals(1, count("SELECT COUNT(*) FROM inventory_ledger WHERE product_id = ?", PRODUCT_ID));
    }

    @Test
    void inventoryWarningsRespectThresholdSoldOutAndVillageScope() {
        inventoryService.adjust(operatorId, VILLAGE_ONE, PRODUCT_ID, 10, 3, "初始入库");
        assertTrue(inventoryService.listWarnings(operatorId, VILLAGE_ONE).isEmpty());

        inventoryService.adjust(operatorId, VILLAGE_ONE, PRODUCT_ID, -8, null, "扣减但保留阈值");
        assertEquals(3, stock("warning_threshold"));
        var lowStock = inventoryService.listWarnings(operatorId, VILLAGE_ONE);
        assertEquals(1, lowStock.size());
        assertEquals("LOW_STOCK", lowStock.get(0).getWarningType());
        assertEquals(2, lowStock.get(0).getAvailableQuantity());

        LocalDateTime expiresAt = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(15);
        inventoryService.reserve("ORD-WARN-SOLD-OUT", VILLAGE_ONE, PRODUCT_ID, 2, expiresAt);
        var soldOut = inventoryService.listWarnings(operatorId, VILLAGE_ONE);
        assertEquals(1, soldOut.size());
        assertEquals("SOLD_OUT", soldOut.get(0).getWarningType());
        assertEquals(0, soldOut.get(0).getAvailableQuantity());

        insertStock(VILLAGE_TWO, 9003L, 1);
        inventoryService.reserve("ORD-WARN-NO-THRESHOLD", VILLAGE_TWO, 9003L, 1, expiresAt);
        assertEquals(2, inventoryService.listWarnings(operatorId, null).size());

        long villageOperator = insertUser("USR-INV-WARNING-VILLAGE");
        grantVillage(villageOperator, VILLAGE_ONE, "inventory:read");
        assertEquals(1, inventoryService.listWarnings(villageOperator, VILLAGE_ONE).size());
        BusinessException denied = assertThrows(BusinessException.class,
                () -> inventoryService.listWarnings(villageOperator, VILLAGE_TWO));
        assertEquals(ErrorCode.FORBIDDEN, denied.errorCode());
    }

    @Test
    void concurrentReservationsNeverOversell() throws Exception {
        insertStock(VILLAGE_ONE, PRODUCT_ID, 5);
        int attempts = 12;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();
        LocalDateTime expiresAt = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(15);
        for (int index = 0; index < attempts; index++) {
            final String orderNo = "ORD-CONC-" + index;
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    inventoryService.reserve(orderNo, VILLAGE_ONE, PRODUCT_ID, 1, expiresAt);
                    return true;
                } catch (BusinessException exception) {
                    assertEquals(ErrorCode.CONFLICT, exception.errorCode());
                    return false;
                }
            }));
        }
        start.countDown();
        int succeeded = 0;
        for (Future<Boolean> future : futures) {
            if (future.get(30, TimeUnit.SECONDS)) {
                succeeded++;
            }
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(5, succeeded);
        assertEquals(0, stock("available_quantity"));
        assertEquals(5, stock("reserved_quantity"));
        assertEquals(0, stock("sold_quantity"));
        assertEquals(5, count("SELECT COUNT(*) FROM inventory_reservation WHERE product_id = ? AND status = 'LOCKED'", PRODUCT_ID));
        assertEquals(5, count("SELECT COUNT(*) FROM inventory_ledger WHERE product_id = ? AND change_type = 'RESERVE'", PRODUCT_ID));
    }

    @Test
    void confirmAndReleaseAreIdempotent() {
        insertStock(VILLAGE_ONE, PRODUCT_ID, 10);
        LocalDateTime expiresAt = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(15);
        inventoryService.reserve("ORD-CONFIRM", VILLAGE_ONE, PRODUCT_ID, 3, expiresAt);
        inventoryService.reserve("ORD-RELEASE", VILLAGE_ONE, PRODUCT_ID, 2, expiresAt);

        inventoryService.confirmOrder("ORD-CONFIRM");
        inventoryService.confirmOrder("ORD-CONFIRM");
        assertEquals(5, stock("available_quantity"));
        assertEquals(2, stock("reserved_quantity"));
        assertEquals(3, stock("sold_quantity"));
        assertEquals("CONFIRMED", reservationStatus("ORD-CONFIRM"));

        inventoryService.releaseOrder("ORD-RELEASE", "取消订单");
        inventoryService.releaseOrder("ORD-RELEASE", "取消订单");
        assertEquals(7, stock("available_quantity"));
        assertEquals(0, stock("reserved_quantity"));
        assertEquals(3, stock("sold_quantity"));
        assertEquals("RELEASED", reservationStatus("ORD-RELEASE"));

        inventoryService.confirmOrder("ORD-RELEASE");
        assertEquals(3, stock("sold_quantity"));
        assertEquals("RELEASED", reservationStatus("ORD-RELEASE"));
    }

    @Test
    void villageScopedOperatorCannotAccessAnotherVillage() {
        long villageOperator = insertUser("USR-INV-VILLAGE");
        grantVillage(villageOperator, VILLAGE_ONE, "inventory:read", "inventory:manage");

        inventoryService.adjust(villageOperator, VILLAGE_ONE, PRODUCT_ID, 4, 1, "本村入库");
        assertEquals(4, stock("available_quantity"));

        BusinessException listDenied = assertThrows(BusinessException.class,
                () -> inventoryService.list(villageOperator, VILLAGE_TWO));
        assertEquals(ErrorCode.FORBIDDEN, listDenied.errorCode());

        BusinessException adjustDenied = assertThrows(BusinessException.class,
                () -> inventoryService.adjust(villageOperator, VILLAGE_TWO, PRODUCT_ID, 1, 1, "跨村入库"));
        assertEquals(ErrorCode.FORBIDDEN, adjustDenied.errorCode());

        insertStock(VILLAGE_TWO, 9002L, 3);
        BusinessException crossVillage = assertThrows(BusinessException.class,
                () -> inventoryService.adjust(villageOperator, VILLAGE_ONE, 9002L, 1, 1, "串村调整"));
        assertEquals(ErrorCode.FORBIDDEN, crossVillage.errorCode());
    }

    private long insertUser(String userNo) {
        jdbcTemplate.update("""
                INSERT INTO identity_user(user_no, nickname, status)
                VALUES (?, ?, 'ACTIVE')
                """, userNo, userNo);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM identity_user WHERE user_no = ?", Long.class, userNo
        );
    }

    private void grantPlatform(long userId) {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES ('TEST_PLATFORM_ROLE', '测试平台角色', 'ACTIVE')
                """);
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = 'TEST_PLATFORM_ROLE'", Long.class
        );
        jdbcTemplate.update("""
                INSERT INTO org_role_permission(role_id, permission_id)
                SELECT ?, id FROM org_permission
                """, roleId);
        jdbcTemplate.update("""
                INSERT INTO org_user_role(user_id, role_id, granted_by, effective_from, status)
                VALUES (?, ?, ?, ?, 'ACTIVE')
                """, userId, roleId, userId, effectiveFrom());
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type, permission_code, effect, effective_from
                ) VALUES ('USER', ?, 'PLATFORM', NULL, 'ALLOW', ?)
                """, userId, effectiveFrom());
    }

    private void grantVillage(long userId, long villageId, String... permissionCodes) {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES ('TEST_VILLAGE_ROLE', '测试村级角色', 'ACTIVE')
                """);
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = 'TEST_VILLAGE_ROLE'", Long.class
        );
        for (String permissionCode : permissionCodes) {
            jdbcTemplate.update("""
                    INSERT INTO org_role_permission(role_id, permission_id)
                    SELECT ?, id FROM org_permission WHERE permission_code = ?
                    """, roleId, permissionCode);
        }
        jdbcTemplate.update("""
                INSERT INTO org_user_role(user_id, role_id, granted_by, effective_from, status)
                VALUES (?, ?, ?, ?, 'ACTIVE')
                """, userId, roleId, userId, effectiveFrom());
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type, target_village_id,
                    permission_code, effect, effective_from
                ) VALUES ('USER', ?, 'VILLAGE', ?, NULL, 'ALLOW', ?)
                """, userId, villageId, effectiveFrom());
    }

    private void insertStock(long villageId, long productId, int quantity) {
        jdbcTemplate.update("""
                INSERT INTO inventory_stock(village_id, product_id, available_quantity)
                VALUES (?, ?, ?)
                """, villageId, productId, quantity);
    }

    private int stock(String column) {
        return scalarInt("SELECT " + column + " FROM inventory_stock WHERE product_id = ?", PRODUCT_ID);
    }

    private int scalarInt(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    private String reservationStatus(String orderNo) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM inventory_reservation WHERE order_no = ?", String.class, orderNo
        );
    }

    private static LocalDateTime effectiveFrom() {
        return LocalDateTime.now(ZoneOffset.UTC).minusDays(1);
    }
}
