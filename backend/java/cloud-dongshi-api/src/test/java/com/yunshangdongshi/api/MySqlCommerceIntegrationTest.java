package com.yunshangdongshi.api;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.finance.application.CommissionAdjustmentService;
import com.yunshangdongshi.finance.application.CommissionMonthlyReconciliationService;
import com.yunshangdongshi.finance.application.FinanceReportExportService;
import com.yunshangdongshi.finance.application.FinanceReportQueryService;
import com.yunshangdongshi.finance.application.CommissionRuleService;
import com.yunshangdongshi.finance.domain.CommissionAccrualRecord;
import com.yunshangdongshi.finance.domain.CommissionAdjustmentRecord;
import com.yunshangdongshi.finance.domain.CommissionRuleRecord;
import com.yunshangdongshi.finance.domain.CommissionRuleVersionRecord;
import com.yunshangdongshi.inventory.application.InventoryService;
import com.yunshangdongshi.logistics.application.LogisticsService;
import com.yunshangdongshi.order.application.CartService;
import com.yunshangdongshi.order.application.OrderContact;
import com.yunshangdongshi.order.application.OrderAddressService;
import com.yunshangdongshi.order.application.OrderCancellationService;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.FreightQuoteStatus;
import com.yunshangdongshi.order.domain.FreightQuoteView;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.payment.application.PaymentService;
import com.yunshangdongshi.payment.application.SandboxPaymentGateway;
import com.yunshangdongshi.payment.application.DailyPaymentReconciliationService;
import com.yunshangdongshi.product.application.ProductPublicationService;
import com.yunshangdongshi.product.application.ProductService;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.system.application.ConfigService;
import com.yunshangdongshi.system.domain.ConfigRecord;
import com.yunshangdongshi.task.application.AsyncTaskService;
import com.yunshangdongshi.task.domain.AsyncTaskRecord;
import com.yunshangdongshi.wallet.application.TeacherWalletBatchService;
import com.yunshangdongshi.wallet.application.TeacherWalletMigrationService;
import com.yunshangdongshi.wallet.application.TeacherWalletQueryService;
import com.yunshangdongshi.wallet.application.TeacherWalletService;
import com.yunshangdongshi.village.application.VillageManagerAssignmentService;
import com.yunshangdongshi.village.application.VillageOperationsDashboardService;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
@SpringBootTest(properties = {
        "spring.datasource.url=${MYSQL_TEST_URL}",
        "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
        "spring.datasource.username=${MYSQL_TEST_USERNAME}",
        "spring.datasource.password=${MYSQL_TEST_PASSWORD}",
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
class MySqlCommerceIntegrationTest {
    @Autowired
    private ProductService productService;

    @Autowired
    private ProductPublicationService productPublicationService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderCancellationService cancellationService;

    @Autowired
    private OrderAddressService orderAddressService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private ConfigService configService;

    @Autowired
    private TeacherWalletService teacherWalletService;

    @Autowired
    private TeacherWalletQueryService teacherWalletQueryService;

    @Autowired
    private TeacherWalletBatchService teacherWalletBatchService;

    @Autowired
    private TeacherWalletMigrationService teacherWalletMigrationService;

    @Autowired
    private CommissionRuleService commissionRuleService;

    @Autowired
    private CommissionAdjustmentService commissionAdjustmentService;

    @Autowired
    private FinanceReportQueryService financeReportQueryService;

    @Autowired
    private FinanceReportExportService financeReportExportService;

    @Autowired
    private CommissionMonthlyReconciliationService commissionMonthlyReconciliationService;

    @Autowired
    private DailyPaymentReconciliationService dailyPaymentReconciliationService;

    @Autowired
    private VillageManagerAssignmentService villageManagerAssignmentService;

    @Autowired
    private VillageOperationsDashboardService villageOperationsDashboardService;

    @Autowired
    private LogisticsService logisticsService;

    @Autowired
    private SandboxPaymentGateway sandboxPaymentGateway;

    @Autowired
    private AsyncTaskService asyncTaskService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long adminId;
    private long buyerId;
    private long villageOne;
    private long categoryId;
    private long productA;

    @BeforeEach
    void setUp() {
        cleanBusinessTables();
        sandboxPaymentGateway.reset();
        adminId = insertUser("USR-MYSQL-ADMIN");
        grantPlatform(adminId);
        buyerId = insertUser("USR-MYSQL-BUYER");
        villageOne = insertVillage("V-MYSQL-ONE", "东石村");
        assignManagerForTest(adminId, villageOne);
        categoryId = jdbcTemplate.queryForObject(
                "SELECT id FROM product_category WHERE category_code = 'AGRI'", Long.class
        );
        productA = createAndPublishProduct(villageOne, "平远脐橙", "10.00");
        inventoryService.adjust(adminId, villageOne, productA, 20, 2, "初始化库存");
        setFreight("6.00");
    }

    @Test
    void partialRefundStatusAndIdempotencyWorkOnMysql() {
        OrderRecord order = createOrder(2, "mysql-order-refund-1");
        Map<String, String> payment = paymentService.createPayment(
                buyerId, order.getOrderNo(), "mysql-pay-refund-1"
        );
        assertEquals("SANDBOX-MERCHANT", payment.get("merchantConfigNo"));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM payment_plan_component WHERE payment_plan_no = ? "
                        + "AND channel_type = 'WECHAT' AND amount = 26.00",
                payment.get("paymentPlanNo")
        ));
        paymentService.callback(
                payment.get("channelTransactionNo") + "|" + payment.get("amount") + "|SUCCESS",
                "sandbox-valid"
        );
        assertEquals("SUCCESS", scalarString(
                "SELECT status FROM payment_plan_component "
                        + "WHERE payment_plan_no = ? AND channel_type = 'WECHAT'",
                payment.get("paymentPlanNo")
        ));

        paymentService.refund(order.getOrderNo(), new BigDecimal("13.00"), "mysql-refund-key-1");
        assertEquals("PART_REFUNDED", orderService.get(order.getOrderNo()).getPaymentStatus());
        assertAmount("13.00", orderService.get(order.getOrderNo()).getRefundedAmount());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM refund_order WHERE order_no = ? "
                        + "AND wechat_refund_amount = 13.00 "
                        + "AND virtual_currency_refund_amount = 0.00 "
                        + "AND status = 'SUCCESS'",
                order.getOrderNo()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM refund_transaction WHERE refund_no = ("
                        + "SELECT refund_no FROM refund_order WHERE order_no = ? "
                        + "AND idempotency_key = 'mysql-refund-key-1') AND status = 'SUCCESS'",
                order.getOrderNo()
        ));

        paymentService.refund(order.getOrderNo(), new BigDecimal("13.00"), "mysql-refund-key-1");
        assertEquals(1, count("SELECT COUNT(*) FROM refund_order WHERE order_no = ?", order.getOrderNo()));
        assertAmount("13.00", orderService.get(order.getOrderNo()).getRefundedAmount());

        BusinessException keyConflict = assertThrows(BusinessException.class,
                () -> paymentService.refund(order.getOrderNo(), new BigDecimal("12.00"), "mysql-refund-key-1"));
        assertEquals(ErrorCode.CONFLICT, keyConflict.errorCode());

        paymentService.refund(order.getOrderNo(), new BigDecimal("13.00"), "mysql-refund-key-2");
        assertEquals("REFUNDED", orderService.get(order.getOrderNo()).getPaymentStatus());
        assertAmount("26.00", orderService.get(order.getOrderNo()).getRefundedAmount());
        assertEquals(2, count("SELECT COUNT(*) FROM refund_order WHERE order_no = ?", order.getOrderNo()));
    }

    @Test
    void commissionRuleAccrualAndRefundAdjustmentWorkOnMysql() {
        CommissionRuleRecord rule = commissionRuleService.createRule(
                adminId,
                new CommissionRuleService.RuleCreateRequest(
                        "MYSQL_COMMISSION_ONE",
                        "MySQL 佣金规则",
                        "VILLAGE",
                        villageOne
                )
        );
        CommissionRuleVersionRecord version =
                commissionRuleService.createVersion(
                        adminId,
                        rule.ruleCode(),
                        new CommissionRuleService.VersionCreateRequest(
                                new BigDecimal("0.125"),
                                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1),
                                null,
                                "MySQL 比例"
                        )
                );
        commissionRuleService.activateVersion(
                adminId, rule.ruleCode(), version.versionNo()
        );

        OrderRecord order = createPaidOrder(
                2,
                "mysql-commission-order",
                "mysql-commission-payment"
        );
        OrderRecord snapshot = orderService.get(order.getOrderNo());
        assertEquals(
                version.id(),
                snapshot.getCommissionRuleVersionId()
        );
        assertAmount("0.125", snapshot.getCommissionRate());
        CommissionAccrualRecord accrual =
                commissionAdjustmentService.accrual(
                        adminId, order.getOrderNo()
                );
        assertEquals("CALCULATED", accrual.status());
        assertAmount("20.00", accrual.commissionBase());
        assertAmount("20.00", accrual.productWechatAmount());
        assertAmount("0.00", accrual.productVirtualAmount());
        assertAmount("2.50", accrual.accruedAmount());
        assertEquals("UNROUNDED", accrual.roundingStatus());
        assertEquals("NOT_SETTLED", accrual.settlementStatus());

        paymentService.refund(
                order.getOrderNo(),
                new BigDecimal("5.00"),
                "mysql-commission-refund"
        );
        CommissionAdjustmentRecord pending =
                commissionAdjustmentService.adjustments(
                        adminId, order.getOrderNo()
                ).stream().findFirst().orElseThrow();
        assertEquals("PENDING_CONFIRMATION", pending.status());
        assertAmount("5.00", pending.refundAmount());
        assertNull(pending.baseReduction());
        assertNull(pending.adjustmentAmount());

        var confirmed = commissionAdjustmentService.confirm(
                adminId,
                pending.adjustmentNo(),
                new CommissionAdjustmentService.ConfirmRequest(
                        new BigDecimal("4.00"),
                        new BigDecimal("0.5000000000"),
                        "MySQL 人工确认退款调整"
                )
        );
        assertFalse(confirmed.replayed());
        assertEquals("CONFIRMED", confirmed.adjustment().status());
        assertAmount("4.00", confirmed.adjustment().baseReduction());
        assertAmount("0.50", confirmed.adjustment().adjustmentAmount());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM commission_adjustment "
                        + "WHERE adjustment_no = ? AND status = 'CONFIRMED'",
                pending.adjustmentNo()
        ));
        assertTrue(commissionAdjustmentService.confirm(
                adminId,
                pending.adjustmentNo(),
                new CommissionAdjustmentService.ConfirmRequest(
                        new BigDecimal("4.00"),
                        new BigDecimal("0.5000000000"),
                        "MySQL 人工确认退款调整"
                )
        ).replayed());
    }

    @Test
    void financeReportAndAuthorizedExportWorkOnMysql() throws Exception {
        CommissionRuleRecord rule = commissionRuleService.createRule(
                adminId,
                new CommissionRuleService.RuleCreateRequest(
                        "MYSQL_FINANCE_REPORT_RULE",
                        "MySQL 财务报表佣金规则",
                        "VILLAGE",
                        villageOne
                )
        );
        CommissionRuleVersionRecord version =
                commissionRuleService.createVersion(
                        adminId,
                        rule.ruleCode(),
                        new CommissionRuleService.VersionCreateRequest(
                                new BigDecimal("0.125"),
                                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1),
                                null,
                                "MySQL 财务报表比例"
                        )
                );
        commissionRuleService.activateVersion(
                adminId, rule.ruleCode(), version.versionNo()
        );
        createPaidOrder(
                2,
                "mysql-finance-report-order",
                "mysql-finance-report-payment"
        );
        Instant fromInclusive = Instant.now().minusSeconds(3600);
        Instant toExclusive = Instant.now().plusSeconds(3600);
        var query = new FinanceReportQueryService.FinanceReportQuery(
                fromInclusive,
                toExclusive,
                villageOne,
                1,
                100
        );
        var report = financeReportQueryService.report(adminId, query);
        assertEquals(1, report.totalRows());
        assertEquals(1, report.summary().orderCount());
        assertAmount("20.00", report.summary().goodsAmount());
        assertAmount("6.00", report.summary().freightAmount());
        assertAmount("26.00", report.summary().paidAmount());
        assertAmount("26.00", report.summary().paidWechatAmount());
        assertAmount("0.00", report.summary().paidVirtualAmount());
        assertAmount("20.00", report.summary().commissionBase());
        assertAmount("2.50", report.summary().accruedCommissionAmount());
        assertEquals("VILLAGE:" + villageOne, report.effectiveScope());

        var export = financeReportExportService.export(adminId, query);
        assertEquals(1, export.task().rowCount());
        assertEquals("VILLAGE", export.task().scopeType());
        assertTrue(export.content().length > 100);
        try (XSSFWorkbook workbook = new XSSFWorkbook(
                new ByteArrayInputStream(export.content())
        )) {
            assertEquals("汇总", workbook.getSheetName(0));
            assertEquals("明细", workbook.getSheetName(1));
            assertEquals(1, workbook.getSheetAt(1).getLastRowNum());
        }
        assertEquals(1, count(
                "SELECT COUNT(*) FROM finance_export_task "
                        + "WHERE export_no = ? AND row_count = 1 "
                        + "AND status = 'COMPLETED'",
                export.exportNo()
        ));
    }

    @Test
    void dailyReconciliationAndMonthlyCommissionCheckWorkOnMysql() {
        CommissionRuleRecord rule = commissionRuleService.createRule(
                adminId,
                new CommissionRuleService.RuleCreateRequest(
                        "MYSQL_RECONCILIATION_RULE",
                        "MySQL 对账佣金规则",
                        "VILLAGE",
                        villageOne
                )
        );
        CommissionRuleVersionRecord version =
                commissionRuleService.createVersion(
                        adminId,
                        rule.ruleCode(),
                        new CommissionRuleService.VersionCreateRequest(
                                new BigDecimal("0.125"),
                                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1),
                                null,
                                "MySQL 对账比例"
                        )
                );
        commissionRuleService.activateVersion(
                adminId, rule.ruleCode(), version.versionNo()
        );
        OrderRecord order = createPaidOrder(
                2,
                "mysql-reconciliation-order",
                "mysql-reconciliation-payment"
        );
        paymentService.refund(
                order.getOrderNo(),
                new BigDecimal("5.00"),
                "mysql-reconciliation-refund"
        );

        LocalDate businessDate = LocalDate.now(ZoneOffset.UTC);
        var request = new DailyPaymentReconciliationService.DailyRunRequest(
                businessDate,
                "WECHAT_SANDBOX",
                null
        );
        var firstRun = dailyPaymentReconciliationService.run(
                adminId, request
        );
        assertFalse(firstRun.replayed());
        assertEquals(1, firstRun.batch().channelPaymentCount());
        assertEquals(1, firstRun.batch().platformPaymentCount());
        assertEquals(1, firstRun.batch().matchedPaymentCount());
        assertEquals(1, firstRun.batch().channelRefundCount());
        assertEquals(1, firstRun.batch().platformRefundCount());
        assertEquals(1, firstRun.batch().matchedRefundCount());
        assertEquals(0, firstRun.batch().discrepancyCount());
        assertEquals(0, firstRun.currentOpenCount());
        assertEquals(2, firstRun.items().size());
        assertTrue(firstRun.items().stream().allMatch(item ->
                "MATCHED".equals(item.differenceType())
        ));
        var replay = dailyPaymentReconciliationService.run(
                adminId, request
        );
        assertTrue(replay.replayed());
        assertEquals(firstRun.batch().batchNo(), replay.batch().batchNo());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM payment_reconciliation_batch"
        ));

        var monthly = commissionMonthlyReconciliationService.check(
                adminId,
                YearMonth.now(ZoneOffset.UTC),
                villageOne
        );
        assertTrue(monthly.balanced());
        assertEquals(1, monthly.totals().accrualCount());
        assertEquals(0, monthly.totals().missingAccrualCount());
        assertEquals(0, monthly.totals().issueCount());
        assertEquals(1, monthly.totals().pendingAdjustmentCount());
        assertAmount("20.00", monthly.totals().commissionBase());
        assertAmount("2.50", monthly.totals().accruedCommissionAmount());
    }

    @Test
    void villageManagerDashboardAndShippingWorkOnMysql() {
        long managerId = insertUser("USR-MYSQL-VILLAGE-MANAGER");
        var assignment = villageManagerAssignmentService.assign(
                adminId,
                villageOne,
                new VillageManagerAssignmentService.AssignRequest(
                        managerId,
                        null,
                        null,
                        "MySQL 村级负责人授权"
                )
        );
        assertEquals("ACTIVE", assignment.status());
        OrderRecord order = createPaidOrder(
                1,
                "mysql-village-ops-order",
                "mysql-village-ops-payment"
        );
        Instant fromInclusive = Instant.now().minusSeconds(172800);
        Instant toExclusive = Instant.now().plusSeconds(172800);
        var dashboard = villageOperationsDashboardService.dashboard(
                managerId,
                villageOne,
                fromInclusive,
                toExclusive
        );
        assertEquals("OPERATIONS", dashboard.accessMode());
        assertEquals(1L, dashboard.metrics().getOrderCount());
        assertEquals(1L, dashboard.metrics().getPendingShipmentCount());
        String packageNo = logisticsService.createPackage(
                managerId,
                order.getOrderNo(),
                "SF",
                "SF-MYSQL-VILLAGE-MANAGER"
        );
        assertTrue(packageNo.startsWith("PKG-"));
        assertEquals("SHIPPED", orderService.get(
                order.getOrderNo()
        ).getDeliveryStatus());
        long villageTwo = insertVillage("V-MYSQL-TWO", "西石村");
        var futureAssignment = villageManagerAssignmentService.assign(
                adminId,
                villageTwo,
                new VillageManagerAssignmentService.AssignRequest(
                        managerId,
                        LocalDateTime.now(ZoneOffset.UTC).plusDays(1),
                        null,
                        "MySQL 未来多村负责人授权"
                )
        );
        assertEquals("ACTIVE", futureAssignment.status());
        assertEquals(
                "OPERATIONS",
                villageOperationsDashboardService.dashboard(
                        managerId,
                        villageOne,
                        fromInclusive,
                        toExclusive
                ).accessMode()
        );
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(
                BusinessException.class,
                () -> villageOperationsDashboardService.dashboard(
                        managerId,
                        villageTwo,
                        fromInclusive,
                        toExclusive
                )
        ).errorCode());
    }

    @Test
    void asyncTaskClaimsAreUniqueAndLeaseRecoveryWorksOnMysql()
            throws Exception {
        LocalDateTime now = asyncTaskService.now();
        for (int index = 0; index < 12; index++) {
            asyncTaskService.enqueue(new AsyncTaskService.TaskCommand(
                    "MYSQL_WORKER_TEST",
                    "mysql-worker-" + index,
                    null,
                    null,
                    null,
                    10,
                    2,
                    now.minusSeconds(1),
                    "mysql-worker-key-" + index,
                    null
            ));
        }
        ExecutorService executor = Executors.newFixedThreadPool(12);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<AsyncTaskRecord>> futures = new ArrayList<>();
        try {
            for (int index = 0; index < 12; index++) {
                int workerIndex = index;
                futures.add(executor.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return asyncTaskService.claimNext(
                            "mysql-contender-" + workerIndex,
                            Duration.ofSeconds(30),
                            now
                    );
                }));
            }
            start.countDown();
            Set<String> taskNos = new HashSet<>();
            List<AsyncTaskRecord> claimed = new ArrayList<>();
            for (Future<AsyncTaskRecord> future : futures) {
                AsyncTaskRecord task = future.get(10, TimeUnit.SECONDS);
                if (task != null) {
                    taskNos.add(task.taskNo());
                    claimed.add(task);
                }
            }
            assertEquals(12, taskNos.size());
            AsyncTaskRecord expired = claimed.getFirst();
            jdbcTemplate.update(
                    "UPDATE async_task SET lease_expires_at = ? WHERE task_no = ?",
                    now.minusSeconds(1),
                    expired.taskNo()
            );
            assertEquals(1, asyncTaskService.recoverExpiredLeases(now));
            assertEquals(1, count(
                    "SELECT COUNT(*) FROM async_task_attempt "
                            + "WHERE task_id = ? AND status = 'LEASE_EXPIRED'",
                    expired.id()
            ));
            assertEquals(1, count(
                    "SELECT COUNT(*) FROM async_task "
                            + "WHERE task_no = ? AND status = 'RETRY_WAIT'",
                    expired.taskNo()
            ));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentReservationDoesNotOversellOnMysql() throws Exception {
        long productB = createAndPublishProduct(villageOne, "并发测试商品", "1.00");
        jdbcTemplate.update(
                "INSERT INTO inventory_stock(village_id, product_id, available_quantity) VALUES (?, ?, 5)",
                villageOne, productB
        );
        int attempts = 12;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();
        LocalDateTime expiresAt = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(15);
        for (int index = 0; index < attempts; index++) {
            final String orderNo = "ORD-MYSQL-CONC-" + index;
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    inventoryService.reserve(orderNo, villageOne, productB, 1, expiresAt);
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
        assertEquals(0, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productB));
        assertEquals(5, scalarInt("SELECT reserved_quantity FROM inventory_stock WHERE product_id = ?", productB));
        assertEquals(5, count("SELECT COUNT(*) FROM inventory_reservation WHERE product_id = ? AND status = 'LOCKED'", productB));
    }

    @Test
    void orderCreationRollsBackOnInsufficientStockOnMysql() {
        cartService.add(buyerId, villageOne, productA, 21);
        BusinessException error = assertThrows(BusinessException.class,
                () -> orderService.create(
                        buyerId, villageOne, "mysql-order-stock-fail",
                        null, defaultContact(), null
                ));
        assertEquals(ErrorCode.CONFLICT, error.errorCode());
        assertTrue(error.getMessage().contains("库存不足"));
        assertEquals(0, count("SELECT COUNT(*) FROM sales_order"));
        assertEquals(0, count("SELECT COUNT(*) FROM inventory_reservation"));
        assertEquals(20, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(0, scalarInt("SELECT reserved_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM shopping_cart_item WHERE user_id = ? AND selected = 1", buyerId
        ));
    }

    @Test
    void cartMergePriceValidationAndIdempotencyWorkOnMysql() {
        List<CartService.MergeItem> items = List.of(
                new CartService.MergeItem(villageOne, productA, 2, new BigDecimal("8.00"))
        );
        cartService.merge(buyerId, "mysql-cart-merge-1", items);
        cartService.merge(buyerId, "mysql-cart-merge-1", items);

        var cart = cartService.list(buyerId, villageOne);
        assertEquals(1, cart.size());
        assertEquals(2, cart.get(0).getQuantity());
        assertEquals("INCREASED", cart.get(0).getPriceChangeType());
        assertAmount("8.00", cart.get(0).getAddedPrice());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM idempotency_record WHERE principal_id = ? "
                        + "AND command_type = 'MERGE' AND idempotency_key = 'mysql-cart-merge-1'",
                buyerId
        ));

        BusinessException keyConflict = assertThrows(BusinessException.class,
                () -> cartService.merge(
                        buyerId,
                        "mysql-cart-merge-1",
                        List.of(new CartService.MergeItem(villageOne, productA, 1, null))
                ));
        assertEquals(ErrorCode.CONFLICT, keyConflict.errorCode());

        jdbcTemplate.update("UPDATE product SET purchase_limit = 1 WHERE id = ?", productA);
        var invalid = cartService.list(buyerId, villageOne).get(0);
        assertEquals("PURCHASE_LIMIT_EXCEEDED", invalid.getInvalidCode());
        BusinessException orderDenied = assertThrows(BusinessException.class,
                () -> orderService.create(
                        buyerId, villageOne, "mysql-cart-limit-order",
                        null, defaultContact(), null
                ));
        assertEquals(ErrorCode.CONFLICT, orderDenied.errorCode());
        assertEquals(0, count(
                "SELECT COUNT(*) FROM sales_order WHERE idempotency_key = 'mysql-cart-limit-order'"
        ));
    }

    @Test
    void negativeInventoryAdjustmentIsRejectedAsBusinessConflict() {
        BusinessException error = assertThrows(BusinessException.class,
                () -> inventoryService.adjust(adminId, villageOne, productA, -21, 2, "超扣"));
        assertEquals(ErrorCode.CONFLICT, error.errorCode());
        assertEquals(20, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(1, count("SELECT COUNT(*) FROM inventory_ledger WHERE product_id = ?", productA));

        inventoryService.adjust(adminId, villageOne, productA, -19, null, "降至预警阈值");
        var warnings = inventoryService.listWarnings(adminId, villageOne);
        assertEquals(1, warnings.size());
        assertEquals("LOW_STOCK", warnings.get(0).getWarningType());
        assertEquals(1, warnings.get(0).getAvailableQuantity());
        assertEquals(2, warnings.get(0).getWarningThreshold().intValue());
    }

    @Test
    void freightRuleVersionAndDeliveryScopeWorkOnMysql() {
        cartService.add(buyerId, villageOne, productA, 2);
        FreightQuoteView configured = orderService.quoteFreight(
                buyerId, villageOne, null, defaultContact()
        );
        assertEquals(FreightQuoteStatus.CONFIGURED, configured.status());
        assertEquals("flat_amount@1|delivery_scope@1", configured.ruleVersion());
        assertAmount("6.00", configured.freightAmount());

        OrderContact outside = new OrderContact(
                "李四",
                "13900000001",
                "北京市",
                "北京市",
                "朝阳区",
                "测试路1号"
        );
        FreightQuoteView notDeliverable = orderService.quoteFreight(
                buyerId, villageOne, null, outside
        );
        assertEquals(FreightQuoteStatus.NOT_DELIVERABLE, notDeliverable.status());
        assertNull(notDeliverable.freightAmount());
        assertNull(notDeliverable.orderAmount());

        configService.upsert(
                adminId,
                new ConfigRecord(
                        "PLATFORM", null, "freight.flat_amount",
                        "NUMBER", "7.50", 0
                )
        );
        OrderRecord order = orderService.create(
                buyerId,
                villageOne,
                "mysql-freight-rule-version",
                null,
                defaultContact(),
                null
        );
        assertEquals("flat_amount@2|delivery_scope@1", order.getFreightRuleVersion());
        assertAmount("27.50", order.getPayAmount());
        assertEquals("平远县", scalarString(
                "SELECT receiver_district FROM sales_order WHERE order_no = ?",
                order.getOrderNo()
        ));
    }

    @Test
    void paidCancellationAndAddressAssistanceWorkOnMysql() {
        OrderRecord paid = createPaidOrder(
                1, "mysql-paid-cancel-order", "mysql-paid-cancel-pay"
        );
        var addressChange = orderAddressService.changeAddress(
                adminId,
                paid.getOrderNo(),
                null,
                new OrderContact(
                        "MySQL改址", "13900000007",
                        "广东省", "梅州市", "平远县", "东石镇MySQL新地址"
                ),
                "MySQL 地址协助验收"
        );
        assertEquals("广东省梅州市平远县东石镇MySQL新地址", addressChange.newAddress());
        assertEquals(1, orderAddressService.listForAdmin(adminId, paid.getOrderNo()).size());

        var request = cancellationService.request(
                buyerId, paid.getOrderNo(), "mysql-cancel-request-1", "MySQL 取消申请"
        );
        var approved = cancellationService.decide(
                adminId,
                request.requestNo(),
                OrderCancellationService.Decision.APPROVE,
                "MySQL 同意取消"
        );
        assertEquals("APPROVED", approved.status());
        OrderRecord cancelled = orderService.get(paid.getOrderNo());
        assertEquals("CANCELLED", cancelled.getOrderStatus());
        assertEquals("REFUNDED", cancelled.getPaymentStatus());
        assertEquals(20, scalarInt(
                "SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA
        ));
        assertEquals(0, scalarInt(
                "SELECT sold_quantity FROM inventory_stock WHERE product_id = ?", productA
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM refund_order WHERE order_no = ?", paid.getOrderNo()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM order_status_history WHERE event_type = 'PAID_CANCEL' "
                        + "AND business_no = ?",
                paid.getOrderNo()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM order_address_change WHERE order_no = ?",
                paid.getOrderNo()
        ));
    }

    @Test
    void teacherWalletConcurrentConsumeDoesNotOverdrawOnMysql() throws Exception {
        long teacherId = insertTeacherProfile(buyerId, "T-MYSQL-WALLET");
        teacherWalletService.issue(
                teacherId,
                new TeacherWalletService.WalletCommand(
                        new BigDecimal("10.00"),
                        "ISSUE_BATCH",
                        "MYSQL-WALLET-ISSUE",
                        "MySQL 并发测试发币",
                        adminId
                )
        );
        ExecutorService executor = Executors.newFixedThreadPool(12);
        CountDownLatch ready = new CountDownLatch(12);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();
        try {
            for (int index = 0; index < 12; index++) {
                int sequence = index;
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    try {
                        teacherWalletService.consume(
                                teacherId,
                                new TeacherWalletService.WalletCommand(
                                        new BigDecimal("1.00"),
                                        "MYSQL_CONCURRENT_CONSUME",
                                        "MYSQL-WALLET-CONSUME-" + sequence,
                                        "MySQL 并发消费",
                                        adminId
                                )
                        );
                        return true;
                    } catch (BusinessException exception) {
                        assertEquals(ErrorCode.CONFLICT, exception.errorCode());
                        return false;
                    }
                }));
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            int success = 0;
            int conflict = 0;
            for (Future<Boolean> future : futures) {
                if (future.get(15, TimeUnit.SECONDS)) {
                    success++;
                } else {
                    conflict++;
                }
            }
            assertEquals(10, success);
            assertEquals(2, conflict);
        } finally {
            executor.shutdownNow();
        }
        assertEquals(0, scalarInt(
                "SELECT available_balance FROM teacher_wallet_account WHERE teacher_id = ?",
                teacherId
        ));
        assertEquals(11, count(
                "SELECT COUNT(*) FROM teacher_wallet_ledger WHERE teacher_id = ?",
                teacherId
        ));
        assertTrue(teacherWalletQueryService.reconcile(adminId, teacherId).balanced());
    }

    @Test
    void teacherWalletBatchAndMigrationWorkOnMysql() {
        long sourceTeacher = insertTeacherProfile(buyerId, "T-MYSQL-BATCH-SOURCE");
        long targetUserId = insertUser("USR-MYSQL-WALLET-TARGET");
        long targetTeacher = insertTeacherProfile(
                targetUserId, "T-MYSQL-BATCH-TARGET"
        );
        var preview = teacherWalletBatchService.preview(
                adminId,
                "mysql-batch-idempotency-1",
                new TeacherWalletBatchService.BatchRequest(
                        1L,
                        "MySQL 批量发放",
                        List.of(new TeacherWalletBatchService.IssueRowRequest(
                                sourceTeacher, new BigDecimal("8.00")
                        ))
                )
        );
        var confirmed = teacherWalletBatchService.confirm(
                adminId, preview.batch().getBatchNo()
        );
        assertEquals("COMPLETED", confirmed.batch().getStatus());
        assertEquals(1, confirmed.batch().getSuccessRows());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM teacher_wallet_ledger WHERE teacher_id = ?",
                sourceTeacher
        ));

        var migration = teacherWalletMigrationService.migrate(
                adminId,
                new TeacherWalletMigrationService.MigrationRequest(
                        sourceTeacher,
                        targetTeacher,
                        new BigDecimal("3.00"),
                        "MYSQL-MIGRATION-001",
                        "MySQL 教师账号迁移"
                )
        );
        assertFalse(migration.replayed());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM teacher_wallet_transfer "
                        + "WHERE migration_no = 'MYSQL-MIGRATION-001'"
        ));
        assertEquals(2, count(
                """
                SELECT COUNT(*) FROM teacher_wallet_ledger
                WHERE business_type = 'ACCOUNT_MIGRATION'
                  AND business_no = 'MYSQL-MIGRATION-001'
                """
        ));
        assertTrue(teacherWalletQueryService.reconcile(
                adminId, sourceTeacher
        ).balanced());
        assertTrue(teacherWalletQueryService.reconcile(
                adminId, targetTeacher
        ).balanced());
        var replay = teacherWalletMigrationService.migrate(
                adminId,
                new TeacherWalletMigrationService.MigrationRequest(
                        sourceTeacher,
                        targetTeacher,
                        new BigDecimal("3.00"),
                        "MYSQL-MIGRATION-001",
                        "MySQL 教师账号迁移"
                )
        );
        assertTrue(replay.replayed());
        assertEquals(3, count(
                "SELECT COUNT(*) FROM teacher_wallet_ledger WHERE teacher_id IN (?, ?)",
                sourceTeacher,
                targetTeacher
        ));
    }

    private OrderRecord createPaidOrder(
            int quantity,
            String orderIdempotencyKey,
            String paymentIdempotencyKey
    ) {
        OrderRecord order = createOrder(quantity, orderIdempotencyKey);
        Map<String, String> payment = paymentService.createPayment(
                buyerId, order.getOrderNo(), paymentIdempotencyKey
        );
        paymentService.callback(
                payment.get("channelTransactionNo") + "|" + payment.get("amount") + "|SUCCESS",
                "sandbox-valid"
        );
        return order;
    }

    private OrderRecord createOrder(int quantity, String idempotencyKey) {
        cartService.add(buyerId, villageOne, productA, quantity);
        return orderService.create(
                buyerId, villageOne, idempotencyKey, null, defaultContact(), null
        );
    }

    private OrderContact defaultContact() {
        return new OrderContact(
                "张三",
                "13800000001",
                "广东省",
                "梅州市",
                "平远县",
                "东石镇1号"
        );
    }

    private long createAndPublishProduct(long villageId, String name, String price) {
        ProductRecord product = new ProductRecord();
        product.setVillageId(villageId);
        product.setCategoryId(categoryId);
        product.setName(name);
        product.setOrigin("广东省梅州市平远县");
        product.setPackageDescription("普通包装");
        product.setUnit("斤");
        product.setSalePrice(new BigDecimal(price));
        ProductRecord created = productService.create(adminId, product);
        String fileNo = ("FIL-MYSQL-" + created.getProductNo()).replace("-", "");
        if (fileNo.length() > 64) {
            fileNo = fileNo.substring(0, 64);
        }
        jdbcTemplate.update("""
                INSERT INTO file_metadata(
                    file_no, object_key, original_name, mime_type, size_bytes, sha256,
                    owner_user_id, village_id, business_type, sensitivity, scan_status, status
                ) VALUES (?, ?, 'product.png', 'image/png', 128, ?, ?, ?, 'PRODUCT_MEDIA', 'INTERNAL', 'CLEAN', 'ACTIVE')
                """, fileNo, "p2/media/" + fileNo + ".png", "a".repeat(64), adminId, villageId);
        productService.replaceMedia(adminId, created.getId(), List.of(fileNo));
        productPublicationService.publish(adminId, created.getId());
        return created.getId();
    }

    private void setFreight(String amount) {
        jdbcTemplate.update("""
                INSERT INTO sys_config(
                    scope_type, scope_id, config_key, config_type, config_value, version, status, updated_by
                ) VALUES ('PLATFORM', 0, 'freight.flat_amount', 'NUMBER', ?, 1, 'ACTIVE', ?)
                """, amount, adminId);
        jdbcTemplate.update("""
                INSERT INTO sys_config(
                    scope_type, scope_id, config_key, config_type, config_value, version, status, updated_by
                ) VALUES (
                    'PLATFORM', 0, 'freight.delivery_scope', 'JSON', ?, 1, 'ACTIVE', ?
                )
                """,
                "[{\"province\":\"广东省\",\"city\":\"梅州市\",\"district\":\"平远县\"}]",
                adminId
        );
    }

    private void cleanBusinessTables() {
        jdbcTemplate.update("DELETE FROM village_manager_assignment");
        jdbcTemplate.update("DELETE FROM async_task_attempt");
        jdbcTemplate.update("DELETE FROM async_task");
        jdbcTemplate.update("DELETE FROM payment_reconciliation");
        jdbcTemplate.update("DELETE FROM payment_reconciliation_batch");
        jdbcTemplate.update("DELETE FROM finance_export_task");
        jdbcTemplate.update("DELETE FROM commission_adjustment");
        jdbcTemplate.update("DELETE FROM commission_accrual");
        jdbcTemplate.update("DELETE FROM commission_rule_version");
        jdbcTemplate.update("DELETE FROM commission_rule");
        jdbcTemplate.update("DELETE FROM teacher_wallet_exception");
        jdbcTemplate.update("DELETE FROM teacher_wallet_correction");
        jdbcTemplate.update("DELETE FROM teacher_wallet_transfer");
        jdbcTemplate.update("DELETE FROM teacher_wallet_issue_item");
        jdbcTemplate.update("DELETE FROM teacher_wallet_issue_batch");
        jdbcTemplate.update("DELETE FROM teacher_wallet_ledger");
        jdbcTemplate.update("DELETE FROM teacher_wallet_account");
        jdbcTemplate.update("DELETE FROM logistics_exception");
        jdbcTemplate.update("DELETE FROM logistics_urge");
        jdbcTemplate.update("DELETE FROM logistics_tracking");
        jdbcTemplate.update("DELETE FROM shipment_package");
        jdbcTemplate.update("DELETE FROM aftersale_outbound");
        jdbcTemplate.update("DELETE FROM aftersale_action");
        jdbcTemplate.update("DELETE FROM aftersale_evidence");
        jdbcTemplate.update("DELETE FROM aftersale_case");
        jdbcTemplate.update("DELETE FROM payment_exception");
        jdbcTemplate.update("DELETE FROM refund_callback_record");
        jdbcTemplate.update("DELETE FROM refund_transaction");
        jdbcTemplate.update("DELETE FROM refund_order");
        jdbcTemplate.update("DELETE FROM payment_transaction");
        jdbcTemplate.update("DELETE FROM payment_plan_component");
        jdbcTemplate.update("DELETE FROM payment_plan");
        jdbcTemplate.update("DELETE FROM payment_merchant_config");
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
        jdbcTemplate.update("DELETE FROM product_review_audit");
        jdbcTemplate.update("DELETE FROM product_review_image");
        jdbcTemplate.update("DELETE FROM product_review");
        jdbcTemplate.update("DELETE FROM product_tag_relation");
        jdbcTemplate.update("DELETE FROM product_tag");
        jdbcTemplate.update("DELETE FROM product_qualification");
        jdbcTemplate.update("DELETE FROM product_media");
        jdbcTemplate.update("DELETE FROM file_metadata");
        jdbcTemplate.update("DELETE FROM product_favorite");
        jdbcTemplate.update("DELETE FROM product");
        jdbcTemplate.update("DELETE FROM sys_config");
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
        jdbcTemplate.update("DELETE FROM identity_account_relation");
        jdbcTemplate.update("DELETE FROM identity_teacher_import_row");
        jdbcTemplate.update("DELETE FROM identity_teacher_import_batch");
        jdbcTemplate.update("DELETE FROM identity_teacher_profile");
        jdbcTemplate.update("DELETE FROM identity_user_address");
        jdbcTemplate.update("DELETE FROM identity_user_profile");
        jdbcTemplate.update("DELETE FROM identity_session");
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
                "SELECT id FROM identity_user WHERE user_no = ?", Long.class, userNo
        );
    }

    private long insertTeacherProfile(long userId, String teacherNo) {
        jdbcTemplate.update("""
                INSERT INTO identity_teacher_profile(
                    teacher_no, user_id, organization_id, prebuilt_name,
                    mobile_hash, status, activated_at
                ) VALUES (
                    ?, ?, 1, ?, ?, 'ACTIVE', CURRENT_TIMESTAMP
                )
                """, teacherNo, userId, teacherNo, "mysql-" + teacherNo);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM identity_teacher_profile WHERE teacher_no = ?",
                Long.class,
                teacherNo
        );
    }

    private long insertVillage(String code, String name) {
        jdbcTemplate.update("""
                INSERT INTO village(village_code, village_name, status)
                VALUES (?, ?, 'ENABLED')
                """, code, name);
        return jdbcTemplate.queryForObject(
                "SELECT id FROM village WHERE village_code = ?", Long.class, code
        );
    }

    private void grantPlatform(long userId) {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES ('MYSQL_TEST_PLATFORM_ROLE', 'MySQL 测试平台角色', 'ACTIVE')
                """);
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = 'MYSQL_TEST_PLATFORM_ROLE'", Long.class
        );
        jdbcTemplate.update("""
                INSERT IGNORE INTO org_role_permission(role_id, permission_id)
                SELECT ?, id FROM org_permission
                """, roleId);
        LocalDateTime effectiveFrom = LocalDateTime.now(ZoneOffset.UTC).minusDays(1);
        jdbcTemplate.update("""
                INSERT INTO org_user_role(user_id, role_id, granted_by, effective_from, status)
                VALUES (?, ?, ?, ?, 'ACTIVE')
                """, userId, roleId, userId, effectiveFrom);
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type, permission_code, effect, effective_from
                ) VALUES ('USER', ?, 'PLATFORM', NULL, 'ALLOW', ?)
                """, userId, effectiveFrom);
    }

    private void assignManagerForTest(long userId, long villageId) {
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = 'MYSQL_TEST_PLATFORM_ROLE'",
                Long.class
        );
        LocalDateTime effectiveFrom = LocalDateTime.now(ZoneOffset.UTC).minusDays(1);
        jdbcTemplate.update("""
                INSERT INTO village_manager_assignment(
                    village_id, village_manager_assignment_no, user_id,
                    role_id, effective_from, status, changed_by, change_reason
                ) VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?, 'MySQL 测试负责人授权')
                """,
                villageId,
                "VMA-MYSQL-" + userId + "-" + villageId,
                userId,
                roleId,
                effectiveFrom,
                userId
        );
    }

    private int scalarInt(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    private String scalarString(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, String.class, args);
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + " but was " + actual);
    }
}







