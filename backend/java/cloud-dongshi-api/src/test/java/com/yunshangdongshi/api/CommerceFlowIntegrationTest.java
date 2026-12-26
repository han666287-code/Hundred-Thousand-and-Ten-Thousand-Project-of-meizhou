package com.yunshangdongshi.api;

import com.yunshangdongshi.aftersale.application.AftersaleService;
import com.yunshangdongshi.aftersale.application.AftersaleEvidenceService;
import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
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
import com.yunshangdongshi.identity.application.IdentityProfileService;
import com.yunshangdongshi.inventory.application.InventoryService;
import com.yunshangdongshi.logistics.application.LogisticsService;
import com.yunshangdongshi.logistics.application.LogisticsConfigurationService;
import com.yunshangdongshi.logistics.persistence.PackageMapper;
import com.yunshangdongshi.order.application.CartService;
import com.yunshangdongshi.order.application.OrderContact;
import com.yunshangdongshi.order.application.OrderAddressService;
import com.yunshangdongshi.order.application.OrderCancellationService;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.CartItemView;
import com.yunshangdongshi.order.domain.OrderAddressChangeRecord;
import com.yunshangdongshi.order.domain.OrderCancellationRequestRecord;
import com.yunshangdongshi.order.domain.FreightQuoteStatus;
import com.yunshangdongshi.order.domain.FreightQuoteView;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.payment.application.PaymentConfigurationService;
import com.yunshangdongshi.payment.application.PaymentGateway;
import com.yunshangdongshi.payment.application.PaymentMerchantService;
import com.yunshangdongshi.payment.application.PaymentPlanQueryService;
import com.yunshangdongshi.payment.application.PaymentReconciliationService;
import com.yunshangdongshi.payment.application.DailyPaymentReconciliationService;
import com.yunshangdongshi.payment.application.PaymentRecoveryService;
import com.yunshangdongshi.payment.application.PaymentReconciliationQueueService;
import com.yunshangdongshi.payment.application.PaymentRefundService;
import com.yunshangdongshi.payment.application.RefundAllocationService;
import com.yunshangdongshi.payment.application.PaymentService;
import com.yunshangdongshi.payment.application.SandboxPaymentGateway;
import com.yunshangdongshi.product.application.ProductAdministrationService;
import com.yunshangdongshi.product.application.ProductDictionaryService;
import com.yunshangdongshi.product.application.ProductPublicationService;
import com.yunshangdongshi.product.application.ProductScheduleService;
import com.yunshangdongshi.product.application.ProductService;
import com.yunshangdongshi.product.domain.ProductCategoryRecord;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.product.domain.ProductTagRecord;
import com.yunshangdongshi.review.application.ReviewService;
import com.yunshangdongshi.review.domain.ProductReviewRecord;
import com.yunshangdongshi.system.application.ConfigService;
import com.yunshangdongshi.system.application.ConfigBoundaryService;
import com.yunshangdongshi.system.application.SensitiveWordService;
import com.yunshangdongshi.system.domain.ConfigRecord;
import com.yunshangdongshi.system.domain.SensitiveWordRuleRecord;
import com.yunshangdongshi.wallet.application.TeacherWalletBatchService;
import com.yunshangdongshi.wallet.application.TeacherWalletCorrectionService;
import com.yunshangdongshi.wallet.application.TeacherWalletExceptionService;
import com.yunshangdongshi.wallet.application.TeacherWalletMigrationService;
import com.yunshangdongshi.wallet.application.TeacherWalletQueryService;
import com.yunshangdongshi.wallet.application.TeacherWalletReportService;
import com.yunshangdongshi.wallet.application.TeacherWalletService;
import com.yunshangdongshi.village.application.VillageManagerAssignmentService;
import com.yunshangdongshi.village.application.VillageOperationsDashboardService;
import com.yunshangdongshi.village.domain.VillageManagerAssignmentRecord;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:commerce_p3;MODE=MySQL;DB_CLOSE_DELAY=-1",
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
class CommerceFlowIntegrationTest {
    @Autowired
    private ProductService productService;

    @Autowired
    private ProductPublicationService productPublicationService;

    @Autowired
    private ProductScheduleService productScheduleService;

    @Autowired
    private ProductAdministrationService productAdministrationService;

    @Autowired
    private ProductDictionaryService productDictionaryService;

    @Autowired
    private SensitiveWordService sensitiveWordService;

    @Autowired
    private ConfigService configService;

    @Autowired
    private ConfigBoundaryService configBoundaryService;

    @Autowired
    private IdentityProfileService identityProfileService;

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
    private PaymentConfigurationService paymentConfigurationService;

    @Autowired
    private PaymentGateway paymentGateway;

    @Autowired
    private PaymentMerchantService paymentMerchantService;

    @Autowired
    private PaymentPlanQueryService paymentPlanQueryService;

    @Autowired
    private PaymentRefundService paymentRefundService;

    @Autowired
    private RefundAllocationService refundAllocationService;

    @Autowired
    private PaymentRecoveryService paymentRecoveryService;

    @Autowired
    private PaymentReconciliationService paymentReconciliationService;

    @Autowired
    private AftersaleService aftersaleService;

    @Autowired
    private AftersaleEvidenceService aftersaleEvidenceService;

    @Autowired
    private LogisticsService logisticsService;

    @Autowired
    private LogisticsConfigurationService logisticsConfigurationService;

    @Autowired
    private PackageMapper packageMapper;

    @Autowired
    private TeacherWalletService teacherWalletService;

    @Autowired
    private TeacherWalletQueryService teacherWalletQueryService;

    @Autowired
    private TeacherWalletBatchService teacherWalletBatchService;

    @Autowired
    private TeacherWalletMigrationService teacherWalletMigrationService;

    @Autowired
    private TeacherWalletCorrectionService teacherWalletCorrectionService;

    @Autowired
    private TeacherWalletExceptionService teacherWalletExceptionService;

    @Autowired
    private TeacherWalletReportService teacherWalletReportService;

    @Autowired
    private ReviewService reviewService;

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
    private PaymentReconciliationQueueService reconciliationQueueService;

    @Autowired
    private VillageManagerAssignmentService villageManagerAssignmentService;

    @Autowired
    private VillageOperationsDashboardService villageOperationsDashboardService;

    @Autowired
    private SandboxPaymentGateway sandboxPaymentGateway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long adminId;
    private long buyerId;
    private long otherUserId;
    private long villageOne;
    private long villageTwo;
    private long categoryId;
    private long productA;
    private long buyerAddressId;

    @BeforeEach
    void setUp() {
        cleanBusinessTables();
        sandboxPaymentGateway.reset();
        adminId = insertUser("USR-COMMERCE-ADMIN");
        grantPlatform(adminId);
        buyerId = insertUser("USR-COMMERCE-BUYER");
        otherUserId = insertUser("USR-COMMERCE-OTHER");
        villageOne = insertVillage("V-COMMERCE-ONE", "东石村");
        villageTwo = insertVillage("V-COMMERCE-TWO", "西石村");
        assignManagerForTest(adminId, villageOne, "TEST_PLATFORM_ROLE");
        assignManagerForTest(adminId, villageTwo, "TEST_PLATFORM_ROLE");
        categoryId = jdbcTemplate.queryForObject(
                "SELECT id FROM product_category WHERE category_code = 'AGRI'", Long.class
        );
        productA = createAndPublishProduct(villageOne, "平远脐橙", "10.00");
        inventoryService.adjust(adminId, villageOne, productA, 20, 2, "初始化库存");
        setFreight("6.00");
        buyerAddressId = identityProfileService.createAddress(
                buyerId,
                new IdentityProfileService.AddressCommand(
                        "张三",
                        "13800000001",
                        "广东省",
                        "梅州市",
                        "平远县",
                        "东石镇1号",
                        true
                )
        ).getId();
    }

    @Test
    void cartIsScopedToVillage() {
        long productTwo = createAndPublishProduct(villageTwo, "西石大米", "8.00");
        BusinessException error = assertThrows(BusinessException.class,
                () -> cartService.add(buyerId, villageOne, productTwo, 1));
        assertEquals(ErrorCode.CONFLICT, error.errorCode());

        cartService.add(buyerId, villageOne, productA, 2);
        List<CartItemView> items = cartService.list(buyerId, villageOne);
        assertEquals(1, items.size());
        assertEquals(productA, items.get(0).getProductId());
        assertEquals(2, items.get(0).getQuantity());
        assertTrue(items.get(0).isSelected());
    }

    @Test
    void cartRetainsInvalidItemsTracksPriceAndSupportsCartOperations() {
        ProductRecord productB = productService.create(
                adminId, buildProduct(villageOne, "购物车校验商品", "10.00")
        );
        attachProductMedia(adminId, villageOne, productB.getId(), productB.getProductNo());
        productPublicationService.publish(adminId, productB.getId());
        inventoryService.adjust(adminId, villageOne, productB.getId(), 5, 1, "购物车校验库存");
        cartService.add(buyerId, villageOne, productB.getId(), 2);

        CartItemView initial = findCartItem(buyerId, villageOne, productB.getId());
        assertTrue(initial.isValid());
        assertAmount("10.00", initial.getAddedPrice());
        assertAmount("10.00", initial.getCurrentPrice());
        assertEquals("NONE", initial.getPriceChangeType());
        assertEquals(5, initial.getAvailableQuantity());

        jdbcTemplate.update("UPDATE product SET sale_price = 12.00 WHERE id = ?", productB.getId());
        CartItemView increased = findCartItem(buyerId, villageOne, productB.getId());
        assertTrue(increased.isValid());
        assertEquals("INCREASED", increased.getPriceChangeType());
        assertAmount("12.00", increased.getCurrentPrice());
        assertAmount("2.00", increased.getPriceDifference());

        jdbcTemplate.update("UPDATE product SET sale_price = 9.00 WHERE id = ?", productB.getId());
        CartItemView decreased = findCartItem(buyerId, villageOne, productB.getId());
        assertEquals("DECREASED", decreased.getPriceChangeType());
        assertAmount("9.00", decreased.getCurrentPrice());

        jdbcTemplate.update("UPDATE product SET purchase_limit = 1 WHERE id = ?", productB.getId());
        CartItemView limitInvalid = findCartItem(buyerId, villageOne, productB.getId());
        assertFalse(limitInvalid.isValid());
        assertEquals("PURCHASE_LIMIT_EXCEEDED", limitInvalid.getInvalidCode());

        jdbcTemplate.update("UPDATE product SET purchase_limit = 3 WHERE id = ?", productB.getId());
        jdbcTemplate.update("UPDATE product SET status = 'SUSPENDED' WHERE id = ?", productB.getId());
        CartItemView unavailable = findCartItem(buyerId, villageOne, productB.getId());
        assertFalse(unavailable.isValid());
        assertEquals("PRODUCT_UNAVAILABLE", unavailable.getInvalidCode());
        assertEquals(1, cartService.list(buyerId, villageOne).size());

        cartService.updateItem(buyerId, unavailable.getId(), null, false);
        BusinessException selectInvalid = assertThrows(BusinessException.class,
                () -> cartService.updateItem(buyerId, unavailable.getId(), null, true));
        assertEquals(ErrorCode.CONFLICT, selectInvalid.errorCode());

        jdbcTemplate.update("UPDATE product SET status = 'ON_SALE' WHERE id = ?", productB.getId());
        inventoryService.adjust(adminId, villageOne, productB.getId(), -4, null, "制造库存不足");
        CartItemView insufficient = findCartItem(buyerId, villageOne, productB.getId());
        assertEquals("INSUFFICIENT_STOCK", insufficient.getInvalidCode());

        inventoryService.adjust(adminId, villageOne, productB.getId(), 4, null, "恢复库存");
        cartService.updateItem(buyerId, unavailable.getId(), 3, true);
        cartService.add(buyerId, villageOne, productA, 1);
        cartService.selectAll(buyerId, villageOne, false);
        assertTrue(cartService.list(buyerId, villageOne).stream()
                .noneMatch(CartItemView::isSelected));
        cartService.selectAll(buyerId, villageOne, true);
        assertTrue(cartService.list(buyerId, villageOne).stream()
                .allMatch(CartItemView::isSelected));

        cartService.deleteMany(buyerId, List.of(unavailable.getId()));
        assertEquals(1, cartService.list(buyerId, villageOne).size());
        assertEquals(productA, cartService.list(buyerId, villageOne).get(0).getProductId());
    }

    @Test
    void cartMergeIsIdempotentPreservesVillagesAndCannotBypassCheckoutRules() {
        ProductRecord productTwo = productService.create(
                adminId, buildProduct(villageTwo, "西石米粉", "8.00")
        );
        attachProductMedia(adminId, villageTwo, productTwo.getId(), productTwo.getProductNo());
        productPublicationService.publish(adminId, productTwo.getId());
        inventoryService.adjust(adminId, villageTwo, productTwo.getId(), 2, 0, "西石库存");

        CartService.MergeResult merged = cartService.merge(
                buyerId,
                "cart-merge-key-1",
                List.of(
                        new CartService.MergeItem(
                                villageOne, productA, 2, new BigDecimal("8.00")
                        ),
                        new CartService.MergeItem(
                                villageTwo, productTwo.getId(), 2, new BigDecimal("8.00")
                        )
                )
        );
        assertEquals(2, merged.mergedItems());
        assertEquals(List.of(villageOne, villageTwo), merged.villageIds());
        CartItemView mergedOne = findCartItem(buyerId, villageOne, productA);
        assertEquals(2, mergedOne.getQuantity());
        assertEquals("INCREASED", mergedOne.getPriceChangeType());
        assertAmount("8.00", mergedOne.getAddedPrice());
        CartItemView mergedTwo = findCartItem(buyerId, villageTwo, productTwo.getId());
        assertEquals(2, mergedTwo.getQuantity());
        assertTrue(mergedTwo.isValid());

        cartService.merge(
                buyerId,
                "cart-merge-key-1",
                List.of(
                        new CartService.MergeItem(
                                villageOne, productA, 2, new BigDecimal("8.00")
                        ),
                        new CartService.MergeItem(
                                villageTwo, productTwo.getId(), 2, new BigDecimal("8.00")
                        )
                )
        );
        assertEquals(2, findCartItem(buyerId, villageOne, productA).getQuantity());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM idempotency_record WHERE principal_id = ? "
                        + "AND command_type = 'MERGE' AND idempotency_key = 'cart-merge-key-1'",
                buyerId
        ));

        BusinessException keyConflict = assertThrows(BusinessException.class,
                () -> cartService.merge(
                        buyerId,
                        "cart-merge-key-1",
                        List.of(new CartService.MergeItem(
                                villageOne, productA, 1, new BigDecimal("10.00")
                        ))
                ));
        assertEquals(ErrorCode.CONFLICT, keyConflict.errorCode());

        jdbcTemplate.update("UPDATE product SET purchase_limit = 1 WHERE id = ?", productA);
        CartItemView limitInvalid = findCartItem(buyerId, villageOne, productA);
        assertEquals("PURCHASE_LIMIT_EXCEEDED", limitInvalid.getInvalidCode());
        BusinessException limitOrder = assertThrows(BusinessException.class,
                () -> orderService.create(
                        buyerId, villageOne, "merge-limit-order", buyerAddressId, null, null
                ));
        assertEquals(ErrorCode.CONFLICT, limitOrder.errorCode());
        assertEquals(0, count(
                "SELECT COUNT(*) FROM sales_order WHERE idempotency_key = 'merge-limit-order'"
        ));

        jdbcTemplate.update("UPDATE product SET purchase_limit = NULL WHERE id = ?", productA);
        cartService.merge(
                buyerId,
                "cart-merge-key-2",
                List.of(new CartService.MergeItem(villageOne, productA, 19, null))
        );
        CartItemView stockInvalid = findCartItem(buyerId, villageOne, productA);
        assertEquals(21, stockInvalid.getQuantity());
        assertEquals("INSUFFICIENT_STOCK", stockInvalid.getInvalidCode());
        BusinessException stockOrder = assertThrows(BusinessException.class,
                () -> orderService.create(
                        buyerId, villageOne, "merge-stock-order", buyerAddressId, null, null
                ));
        assertEquals(ErrorCode.CONFLICT, stockOrder.errorCode());
        assertEquals(0, count(
                "SELECT COUNT(*) FROM sales_order WHERE idempotency_key = 'merge-stock-order'"
        ));
        assertEquals(1, cartService.list(buyerId, villageTwo).size());
    }

    @Test
    void villageScopedManagerCannotManageAnotherVillageProduct() {
        long villageManager = insertUser("USR-COMMERCE-VILLAGE");
        grantVillage(villageManager, villageOne, "product:manage", "product:read");

        BusinessException deniedCreate = assertThrows(BusinessException.class,
                () -> productService.create(villageManager, buildProduct(villageTwo, "跨村商品", "9.00")));
        assertEquals(ErrorCode.FORBIDDEN, deniedCreate.errorCode());

        ProductRecord draft = productService.create(adminId, buildProduct(villageTwo, "西石脐橙", "9.00"));
        BusinessException deniedPublish = assertThrows(BusinessException.class,
                () -> productPublicationService.publish(villageManager, draft.getId()));
        assertEquals(ErrorCode.FORBIDDEN, deniedPublish.errorCode());
    }

    @Test
    void illegalProductCannotBePublished() {
        ProductRecord draft = productService.create(adminId, buildProduct(villageOne, "违禁商品测试", "9.00"));
        BusinessException error = assertThrows(BusinessException.class,
                () -> productPublicationService.publish(adminId, draft.getId()));
        assertEquals(ErrorCode.CONFLICT, error.errorCode());
        assertNotEquals("ON_SALE", scalarString("SELECT status FROM product WHERE id = ?", draft.getId()));
    }

    @Test
    void orderCreatesImmutableSnapshotAndIsIdempotent() {
        cartService.add(buyerId, villageOne, productA, 2);
        OrderRecord order = orderService.create(
                buyerId, villageOne, "order-idem-1", buyerAddressId, null, "尽快发货"
        );

        OrderRecord loaded = orderService.get(order.getOrderNo());
        assertEquals("PENDING_PAYMENT", loaded.getOrderStatus());
        assertEquals("UNPAID", loaded.getPaymentStatus());
        assertAmount("20.00", loaded.getTotalAmount());
        assertAmount("6.00", loaded.getFreightAmount());
        assertAmount("26.00", loaded.getPayAmount());
        assertEquals("广东省梅州市平远县东石镇1号", scalarString(
                "SELECT receiver_address FROM sales_order WHERE order_no = ?", loaded.getOrderNo()
        ));
        assertEquals("广东省", scalarString(
                "SELECT receiver_province FROM sales_order WHERE order_no = ?", loaded.getOrderNo()
        ));
        assertEquals("梅州市", scalarString(
                "SELECT receiver_city FROM sales_order WHERE order_no = ?", loaded.getOrderNo()
        ));
        assertEquals("平远县", scalarString(
                "SELECT receiver_district FROM sales_order WHERE order_no = ?", loaded.getOrderNo()
        ));
        assertEquals("flat_amount@1|delivery_scope@1", loaded.getFreightRuleVersion());
        assertEquals("平远脐橙", scalarString(
                "SELECT product_name FROM sales_order_item WHERE order_id = ?", loaded.getId()
        ));
        assertAmount("10.00", jdbcTemplate.queryForObject(
                "SELECT sale_price FROM sales_order_item WHERE order_id = ?", BigDecimal.class, loaded.getId()
        ));
        var items = orderService.listItemsForUser(buyerId, order.getOrderNo());
        assertEquals(1, items.size());
        assertEquals("平远脐橙", items.get(0).getProductName());
        assertEquals(2, items.get(0).getQuantity());
        BusinessException foreignItems = assertThrows(BusinessException.class,
                () -> orderService.listItemsForUser(otherUserId, order.getOrderNo()));
        assertEquals(ErrorCode.NOT_FOUND, foreignItems.errorCode());
        assertEquals(18, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(2, scalarInt("SELECT reserved_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(0, count("SELECT COUNT(*) FROM shopping_cart_item WHERE user_id = ? AND selected = 1", buyerId));

        OrderRecord replay = orderService.create(
                buyerId, villageOne, "order-idem-1", null,
                new OrderContact("李四", "13900000000", "广东省", "梅州市", "平远县", "其他地址"),
                null
        );
        assertEquals(order.getOrderNo(), replay.getOrderNo());
        assertEquals(1, count("SELECT COUNT(*) FROM sales_order WHERE user_id = ?", buyerId));
        assertEquals(2, scalarInt("SELECT reserved_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals("张三", scalarString("SELECT receiver_name FROM sales_order WHERE order_no = ?", order.getOrderNo()));

        jdbcTemplate.update("UPDATE product SET name = '改名脐橙', sale_price = 99.00 WHERE id = ?", productA);
        OrderRecord afterPriceChange = orderService.get(order.getOrderNo());
        assertAmount("26.00", afterPriceChange.getPayAmount());
        assertEquals("平远脐橙", scalarString(
                "SELECT product_name FROM sales_order_item WHERE order_id = ?", loaded.getId()
        ));
        assertAmount("10.00", jdbcTemplate.queryForObject(
                "SELECT sale_price FROM sales_order_item WHERE order_id = ?", BigDecimal.class, loaded.getId()
        ));
    }

    @Test
    void orderCreationRollsBackWhenStockIsInsufficient() {
        cartService.add(buyerId, villageOne, productA, 21);
        BusinessException error = assertThrows(BusinessException.class,
                () -> orderService.create(
                        buyerId, villageOne, "order-stock-fail", buyerAddressId, null, null
                ));
        assertEquals(ErrorCode.CONFLICT, error.errorCode());
        assertTrue(error.getMessage().contains("库存不足"));
        assertEquals(0, count("SELECT COUNT(*) FROM sales_order"));
        assertEquals(0, count("SELECT COUNT(*) FROM sales_order_item"));
        assertEquals(0, count("SELECT COUNT(*) FROM inventory_reservation"));
        assertEquals(20, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(0, scalarInt("SELECT reserved_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM shopping_cart_item WHERE user_id = ? AND selected = 1", buyerId
        ));
    }

    @Test
    void freightMustBeConfiguredBeforeCreatingOrder() {
        jdbcTemplate.update("DELETE FROM sys_config");
        cartService.add(buyerId, villageOne, productA, 1);
        FreightQuoteView quote = orderService.quoteFreight(
                buyerId, villageOne, buyerAddressId, null
        );
        assertEquals(FreightQuoteStatus.UNCONFIGURED, quote.status());
        assertNull(quote.freightAmount());
        assertNull(quote.orderAmount());
        assertNull(quote.ruleVersion());
        assertTrue(quote.reason().contains("运费"));

        BusinessException error = assertThrows(BusinessException.class,
                () -> orderService.create(
                        buyerId, villageOne, "order-no-freight", buyerAddressId, null, null
                ));
        assertEquals(ErrorCode.CONFLICT, error.errorCode());
        assertTrue(error.getMessage().contains("运费"));
        assertEquals(0, count("SELECT COUNT(*) FROM sales_order"));
        assertEquals(20, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM shopping_cart_item WHERE user_id = ? AND selected = 1", buyerId
        ));
    }

    @Test
    void configBoundariesExposeNoDefaultsAndRejectUnconfirmedKeys() {
        ConfigBoundaryService.BoundaryView view =
                configBoundaryService.view(adminId);
        assertTrue(view.items().stream().anyMatch(item ->
                "GAP-013".equals(item.gapCode())
                        && "POINTS".equals(item.domain())
                        && !item.executionEnabled()
                        && item.configKey() == null
                        && item.configValue() == null
                        && "DISABLED_UNCONFIRMED".equals(item.status())
        ));
        assertTrue(view.items().stream().anyMatch(item ->
                "freight.flat_amount".equals(item.configKey())
                        && item.executionEnabled()
                        && item.editable()
                        && item.configured()
        ));
        assertTrue(view.externalReadiness().stream().allMatch(item ->
                !item.productionEnabled()
        ));

        BusinessException unconfirmed = assertThrows(
                BusinessException.class,
                () -> configService.upsert(
                        adminId,
                        new ConfigRecord(
                                "PLATFORM",
                                null,
                                "points.auto.enabled",
                                "BOOLEAN",
                                "true",
                                0
                        )
                )
        );
        assertEquals(ErrorCode.CONFLICT, unconfirmed.errorCode());

        BusinessException unknown = assertThrows(
                BusinessException.class,
                () -> configService.upsert(
                        adminId,
                        new ConfigRecord(
                                "PLATFORM",
                                null,
                                "unknown.config",
                                "BOOLEAN",
                                "true",
                                0
                        )
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, unknown.errorCode());

        configService.upsert(
                adminId,
                new ConfigRecord(
                        "PLATFORM",
                        null,
                        " freight.flat_amount ",
                        "NUMBER",
                        "8.00",
                        0
                )
        );
        assertTrue(configBoundaryService.view(adminId).items().stream()
                .anyMatch(item ->
                        "freight.flat_amount".equals(item.configKey())
                                && "8.00".equals(item.configValue())
                ));

        configService.upsert(
                adminId,
                new ConfigRecord(
                        "PLATFORM",
                        null,
                        "freight.flat_amount",
                        "NUMBER",
                        null,
                        0
                )
        );
        cartService.add(buyerId, villageOne, productA, 1);
        FreightQuoteView quote = orderService.quoteFreight(
                buyerId, villageOne, buyerAddressId, null
        );
        assertEquals(FreightQuoteStatus.UNCONFIGURED, quote.status());
        assertNull(quote.freightAmount());
        assertTrue(configBoundaryService.view(adminId).items().stream()
                .anyMatch(item ->
                        "freight.flat_amount".equals(item.configKey())
                                && !item.configured()
                                && item.configValue() == null
                                && "NOT_CONFIGURED".equals(item.status())
                ));
    }

    @Test
    void freightQuoteIncludesRuleVersionDeliveryScopeAndAddressSnapshot() {
        cartService.add(buyerId, villageOne, productA, 2);

        FreightQuoteView configured = orderService.quoteFreight(
                buyerId, villageOne, buyerAddressId, null
        );
        assertEquals(FreightQuoteStatus.CONFIGURED, configured.status());
        assertEquals("EXPRESS", configured.deliveryMode());
        assertAmount("20.00", configured.goodsAmount());
        assertAmount("6.00", configured.freightAmount());
        assertAmount("26.00", configured.orderAmount());
        assertEquals("flat_amount@1|delivery_scope@1", configured.ruleVersion());

        long outsideAddressId = identityProfileService.createAddress(
                buyerId,
                new IdentityProfileService.AddressCommand(
                        "李四",
                        "13900000001",
                        "北京市",
                        "北京市",
                        "朝阳区",
                        "测试路1号",
                        false
                )
        ).getId();
        FreightQuoteView notDeliverable = orderService.quoteFreight(
                buyerId, villageOne, outsideAddressId, null
        );
        assertEquals(FreightQuoteStatus.NOT_DELIVERABLE, notDeliverable.status());
        assertNull(notDeliverable.freightAmount());
        assertNull(notDeliverable.orderAmount());
        assertEquals("flat_amount@1|delivery_scope@1", notDeliverable.ruleVersion());
        BusinessException denied = assertThrows(BusinessException.class,
                () -> orderService.create(
                        buyerId, villageOne, "outside-scope", outsideAddressId, null, null
                ));
        assertEquals(ErrorCode.CONFLICT, denied.errorCode());
        assertTrue(denied.getMessage().contains("配送范围"));
        assertEquals(0, count("SELECT COUNT(*) FROM sales_order"));

        cartService.add(otherUserId, villageOne, productA, 1);
        BusinessException foreignAddress = assertThrows(BusinessException.class,
                () -> orderService.quoteFreight(
                        otherUserId, villageOne, buyerAddressId, null
                ));
        assertEquals(ErrorCode.NOT_FOUND, foreignAddress.errorCode());

        configService.upsert(
                adminId,
                new ConfigRecord(
                        "PLATFORM", null, "freight.flat_amount",
                        "NUMBER", "7.50", 0
                )
        );
        FreightQuoteView updated = orderService.quoteFreight(
                buyerId, villageOne, buyerAddressId, null
        );
        assertEquals("flat_amount@2|delivery_scope@1", updated.ruleVersion());
        assertAmount("7.50", updated.freightAmount());

        OrderContact contact = new OrderContact(
                "王五",
                "13700000001",
                "广东省",
                "梅州市",
                "平远县",
                "东石镇2号"
        );
        OrderRecord order = orderService.create(
                buyerId, villageOne, "freight-version-snapshot", null, contact, "规则版本快照"
        );
        assertEquals("flat_amount@2|delivery_scope@1", order.getFreightRuleVersion());
        assertAmount("27.50", order.getPayAmount());
        assertEquals("王五", scalarString(
                "SELECT receiver_name FROM sales_order WHERE order_no = ?", order.getOrderNo()
        ));
        assertEquals("广东省梅州市平远县东石镇2号", scalarString(
                "SELECT receiver_address FROM sales_order WHERE order_no = ?", order.getOrderNo()
        ));
        assertEquals("平远县", scalarString(
                "SELECT receiver_district FROM sales_order WHERE order_no = ?", order.getOrderNo()
        ));

        cartService.add(buyerId, villageOne, productA, 1);
        jdbcTemplate.update("""
                UPDATE sys_config
                SET config_value = '{"invalid":"scope"}'
                WHERE config_key = 'freight.delivery_scope'
                """);
        BusinessException invalidConfig = assertThrows(BusinessException.class,
                () -> orderService.quoteFreight(
                        buyerId, villageOne, buyerAddressId, null
                ));
        assertEquals(ErrorCode.CONFLICT, invalidConfig.errorCode());
        assertTrue(invalidConfig.getMessage().contains("配送范围配置不合法"));
        assertEquals(1, count("SELECT COUNT(*) FROM sales_order"));
    }

    @Test
    void paymentCallbackVerifiesSignatureAndAmountAndIsIdempotent() {
        OrderRecord order = createOrder(2, "order-pay-1");
        Map<String, String> created = paymentService.createPayment(buyerId, order.getOrderNo(), "pay-key-1");
        String planNo = created.get("paymentPlanNo");
        String channelTransactionNo = created.get("channelTransactionNo");
        assertNotNull(planNo);
        assertNotNull(channelTransactionNo);
        assertEquals("26.00", created.get("amount"));
        assertEquals("26.00", created.get("wechatAmount"));
        assertEquals("0.00", created.get("virtualCurrencyAmount"));
        assertEquals("SANDBOX-MERCHANT", created.get("merchantConfigNo"));
        assertEquals("1", created.get("compositionVersion"));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM payment_plan_component WHERE payment_plan_no = ? "
                        + "AND channel_type = 'WECHAT' AND status = 'PENDING' AND amount = 26.00",
                planNo
        ));

        Map<String, String> replay = paymentService.createPayment(buyerId, order.getOrderNo(), "pay-key-1");
        assertEquals(planNo, replay.get("paymentPlanNo"));
        assertEquals(channelTransactionNo, replay.get("channelTransactionNo"));
        assertEquals("26.00", replay.get("amount"));
        assertEquals("PENDING", replay.get("status"));
        BusinessException keyReuse = assertThrows(BusinessException.class,
                () -> paymentService.createPayment(buyerId, "ORD-OTHER", "pay-key-1"));
        assertEquals(ErrorCode.CONFLICT, keyReuse.errorCode());
        assertEquals(1, count("SELECT COUNT(*) FROM payment_plan WHERE order_no = ?", order.getOrderNo()));

        BusinessException foreign = assertThrows(BusinessException.class,
                () -> paymentService.createPayment(otherUserId, order.getOrderNo(), "pay-key-other"));
        assertEquals(ErrorCode.CONFLICT, foreign.errorCode());

        BusinessException badSignature = assertThrows(BusinessException.class,
                () -> paymentService.callback(channelTransactionNo + "|26.00|SUCCESS", "invalid-signature"));
        assertEquals(ErrorCode.BAD_REQUEST, badSignature.errorCode());

        BusinessException badAmount = assertThrows(BusinessException.class,
                () -> paymentService.callback(channelTransactionNo + "|25.00|SUCCESS", "sandbox-valid"));
        assertEquals(ErrorCode.CONFLICT, badAmount.errorCode());
        assertEquals("UNPAID", orderService.get(order.getOrderNo()).getPaymentStatus());
        assertEquals("PENDING", scalarString(
                "SELECT status FROM payment_plan WHERE payment_plan_no = ?", planNo
        ));
        assertEquals("PENDING", scalarString(
                "SELECT status FROM payment_transaction WHERE channel_transaction_no = ?", channelTransactionNo
        ));
        assertEquals(2, scalarInt("SELECT reserved_quantity FROM inventory_stock WHERE product_id = ?", productA));

        paymentService.callback(channelTransactionNo + "|26.00|SUCCESS", "sandbox-valid");
        OrderRecord paid = orderService.get(order.getOrderNo());
        assertEquals("PAID", paid.getOrderStatus());
        assertEquals("PAID", paid.getPaymentStatus());
        assertAmount("26.00", paid.getPaidAmount());
        assertEquals("PAID", scalarString(
                "SELECT status FROM payment_plan WHERE payment_plan_no = ?", planNo
        ));
        assertEquals("SUCCESS", scalarString(
                "SELECT status FROM payment_transaction WHERE channel_transaction_no = ?", channelTransactionNo
        ));
        assertEquals("SUCCESS", scalarString(
                "SELECT status FROM payment_plan_component "
                        + "WHERE payment_plan_no = ? AND channel_type = 'WECHAT'",
                planNo
        ));
        var items = orderService.listItemsForUser(buyerId, order.getOrderNo());
        assertEquals(1, items.size());
        assertEquals("平远脐橙", items.get(0).getProductName());
        assertEquals(2, items.get(0).getQuantity());
        BusinessException foreignItems = assertThrows(BusinessException.class,
                () -> orderService.listItemsForUser(otherUserId, order.getOrderNo()));
        assertEquals(ErrorCode.NOT_FOUND, foreignItems.errorCode());
        assertEquals(18, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(0, scalarInt("SELECT reserved_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(2, scalarInt("SELECT sold_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM order_status_history WHERE order_id = ? AND event_type = 'PAYMENT_SUCCESS'",
                order.getId()
        ));

        paymentService.callback(channelTransactionNo + "|26.00|SUCCESS", "sandbox-valid");
        OrderRecord afterReplay = orderService.get(order.getOrderNo());
        assertAmount("26.00", afterReplay.getPaidAmount());
        assertEquals(2, scalarInt("SELECT sold_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM order_status_history WHERE order_id = ? AND event_type = 'PAYMENT_SUCCESS'",
                order.getId()
        ));
    }

    @Test
    void refundRespectsRefundableLimitAndIdempotency() {
        OrderRecord order = createPaidOrder(2, "order-refund-1", "pay-refund-1");

        paymentService.refund(order.getOrderNo(), new BigDecimal("13.00"), "refund-key-1");
        assertEquals(1, count("SELECT COUNT(*) FROM refund_order WHERE order_no = ?", order.getOrderNo()));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM refund_order WHERE order_no = ? "
                        + "AND wechat_refund_amount = 13.00 "
                        + "AND virtual_currency_refund_amount = 0.00 "
                        + "AND merchant_config_no = 'SANDBOX-MERCHANT' AND status = 'SUCCESS'",
                order.getOrderNo()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM refund_transaction WHERE refund_no = ("
                        + "SELECT refund_no FROM refund_order WHERE order_no = ? AND idempotency_key = ?"
                        + ") AND status = 'SUCCESS' AND amount = 13.00",
                order.getOrderNo(), "refund-key-1"
        ));
        assertAmount("13.00", orderService.get(order.getOrderNo()).getRefundedAmount());
        assertEquals("PART_REFUNDED", orderService.get(order.getOrderNo()).getPaymentStatus());

        paymentService.refund(order.getOrderNo(), new BigDecimal("13.00"), "refund-key-1");
        assertEquals(1, count("SELECT COUNT(*) FROM refund_order WHERE order_no = ?", order.getOrderNo()));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM refund_transaction WHERE refund_no = ("
                        + "SELECT refund_no FROM refund_order WHERE order_no = ? AND idempotency_key = ?"
                        + ")",
                order.getOrderNo(), "refund-key-1"
        ));
        assertAmount("13.00", orderService.get(order.getOrderNo()).getRefundedAmount());

        BusinessException keyConflict = assertThrows(BusinessException.class,
                () -> paymentService.refund(order.getOrderNo(), new BigDecimal("12.00"), "refund-key-1"));
        assertEquals(ErrorCode.CONFLICT, keyConflict.errorCode());

        BusinessException over = assertThrows(BusinessException.class,
                () -> paymentService.refund(order.getOrderNo(), new BigDecimal("14.00"), "refund-key-2"));
        assertEquals(ErrorCode.CONFLICT, over.errorCode());
        assertEquals(1, count("SELECT COUNT(*) FROM refund_order WHERE order_no = ?", order.getOrderNo()));
        assertAmount("13.00", orderService.get(order.getOrderNo()).getRefundedAmount());

        paymentService.refund(order.getOrderNo(), new BigDecimal("13.00"), "refund-key-3");
        assertEquals(2, count("SELECT COUNT(*) FROM refund_order WHERE order_no = ?", order.getOrderNo()));
        assertAmount("26.00", orderService.get(order.getOrderNo()).getRefundedAmount());
        assertEquals("REFUNDED", orderService.get(order.getOrderNo()).getPaymentStatus());

        BusinessException exhausted = assertThrows(BusinessException.class,
                () -> paymentService.refund(order.getOrderNo(), new BigDecimal("0.01"), "refund-key-4"));
        assertEquals(ErrorCode.CONFLICT, exhausted.errorCode());
    }

    @Test
    void refundAllocationUnknownResultAndDuplicateCallbackAreSafe() {
        var first = refundAllocationService.allocate(
                new BigDecimal("5.00"),
                new BigDecimal("10.00"),
                new BigDecimal("10.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
        assertAmount("5.00", first.wechatAmount());
        assertAmount("0.00", first.virtualCurrencyAmount());
        var mixed = refundAllocationService.allocate(
                new BigDecimal("15.00"),
                new BigDecimal("10.00"),
                new BigDecimal("10.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
        assertAmount("10.00", mixed.wechatAmount());
        assertAmount("5.00", mixed.virtualCurrencyAmount());
        var remaining = refundAllocationService.allocate(
                new BigDecimal("10.00"),
                new BigDecimal("10.00"),
                new BigDecimal("10.00"),
                new BigDecimal("6.00"),
                new BigDecimal("2.00")
        );
        assertAmount("4.00", remaining.wechatAmount());
        assertAmount("6.00", remaining.virtualCurrencyAmount());
        BusinessException overComposition = assertThrows(BusinessException.class,
                () -> refundAllocationService.allocate(
                        new BigDecimal("13.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("6.00"),
                        new BigDecimal("2.00")
                ));
        assertEquals(ErrorCode.CONFLICT, overComposition.errorCode());

        OrderRecord order = createPaidOrder(1, "order-refund-unknown", "pay-refund-unknown");
        String planNo = scalarString(
                "SELECT payment_plan_no FROM payment_plan WHERE order_no = ?",
                order.getOrderNo()
        );
        jdbcTemplate.update("""
                INSERT INTO refund_order(
                    refund_no, order_no, payment_plan_no, amount,
                    wechat_refund_amount, virtual_currency_refund_amount,
                    merchant_config_no, composition_version, status, idempotency_key
                ) VALUES (
                    'RFD-UNKNOWN-TEST', ?, ?, 5.00, 5.00, 0.00,
                    'SANDBOX-MERCHANT', 1, 'PENDING', 'refund-unknown-test'
                )
                """, order.getOrderNo(), planNo);
        jdbcTemplate.update("""
                INSERT INTO refund_transaction(
                    attempt_no, refund_no, channel, merchant_config_no, amount, status
                ) VALUES (
                    'RFT-UNKNOWN-TEST', 'RFD-UNKNOWN-TEST', 'WECHAT',
                    'SANDBOX-MERCHANT', 5.00, 'PENDING'
                )
                """);

        paymentRefundService.applyChannelResult(
                "RFD-UNKNOWN-TEST",
                "RFT-UNKNOWN-TEST",
                "CH-REFUND-UNKNOWN",
                PaymentGateway.RefundState.UNKNOWN,
                "渠道退款结果超时未知"
        );
        assertEquals("UNKNOWN", scalarString(
                "SELECT status FROM refund_order WHERE refund_no = 'RFD-UNKNOWN-TEST'"
        ));
        assertEquals("UNKNOWN", scalarString(
                "SELECT status FROM refund_transaction WHERE attempt_no = 'RFT-UNKNOWN-TEST'"
        ));
        assertAmount("0.00", orderService.get(order.getOrderNo()).getRefundedAmount());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM payment_exception WHERE order_no = ? "
                        + "AND exception_type = 'REFUND_RESULT_UNKNOWN' AND status = 'OPEN'",
                order.getOrderNo()
        ));

        String payload = "RFD-UNKNOWN-TEST|CH-REFUND-UNKNOWN|5.00|SUCCESS";
        var settled = paymentRefundService.callback(payload, "sandbox-valid");
        assertEquals("SUCCESS", settled.status());
        assertAmount("5.00", orderService.get(order.getOrderNo()).getRefundedAmount());
        assertEquals("PART_REFUNDED", orderService.get(order.getOrderNo()).getPaymentStatus());
        assertEquals("SUCCESS", scalarString(
                "SELECT status FROM refund_transaction WHERE attempt_no = 'RFT-UNKNOWN-TEST'"
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM refund_callback_record WHERE refund_no = 'RFD-UNKNOWN-TEST'"
        ));

        var replay = paymentRefundService.callback(payload, "sandbox-valid");
        assertEquals("SUCCESS", replay.status());
        assertAmount("5.00", orderService.get(order.getOrderNo()).getRefundedAmount());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM refund_callback_record WHERE refund_no = 'RFD-UNKNOWN-TEST'"
        ));
    }

    @Test
    void aftersaleSupportsReissueExchangeCompensationAndUserConfirm() {
        OrderRecord orderReissue = createPaidOrder(2, "order-reissue-1", "pay-reissue-1");
        Long itemReissue = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, orderReissue.getId()
        );
        AftersaleRecord reissueRecord = aftersaleService.create(
                buyerId, orderReissue.getOrderNo(), itemReissue, "REISSUE", "少发1件",
                List.of(insertFileMetadata(
                        buyerId, villageOne, "AFT-REISSUE-1", "image/png"
                ))
        );
        BusinessException buyerResponse = assertThrows(BusinessException.class,
                () -> aftersaleService.processReissue(buyerId, reissueRecord.getAftersaleNo(), 1, "越权补发"));
        assertEquals(ErrorCode.FORBIDDEN, buyerResponse.errorCode());

        aftersaleService.processReissue(adminId, reissueRecord.getAftersaleNo(), 1, "补发1件");
        assertEquals("COMPLETED", scalarString(
                "SELECT status FROM aftersale_case WHERE aftersale_no = ?", reissueRecord.getAftersaleNo()
        ));
        assertEquals("REISSUE", scalarString(
                "SELECT resolution_type FROM aftersale_case WHERE aftersale_no = ?", reissueRecord.getAftersaleNo()
        ));
        assertEquals(17, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM aftersale_outbound WHERE aftersale_no = ? AND outbound_type = 'REISSUE' AND quantity = 1",
                reissueRecord.getAftersaleNo()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM inventory_ledger WHERE business_no = ? AND change_type = 'AFTERSALE_OUTBOUND'",
                reissueRecord.getAftersaleNo()
        ));
        aftersaleService.processReissue(adminId, reissueRecord.getAftersaleNo(), 1, "补发1件");
        assertEquals(17, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        BusinessException replayConflict = assertThrows(BusinessException.class,
                () -> aftersaleService.processReissue(adminId, reissueRecord.getAftersaleNo(), 2, "重复补发"));
        assertEquals(ErrorCode.CONFLICT, replayConflict.errorCode());

        BusinessException otherConfirm = assertThrows(BusinessException.class,
                () -> aftersaleService.confirmResult(otherUserId, reissueRecord.getAftersaleNo()));
        assertEquals(ErrorCode.NOT_FOUND, otherConfirm.errorCode());
        aftersaleService.confirmResult(buyerId, reissueRecord.getAftersaleNo());
        assertEquals(1, scalarInt(
                "SELECT user_confirmed FROM aftersale_case WHERE aftersale_no = ?", reissueRecord.getAftersaleNo()
        ));
        aftersaleService.confirmResult(buyerId, reissueRecord.getAftersaleNo());

        OrderRecord orderExchange = createPaidOrder(1, "order-exchange-1", "pay-exchange-1");
        Long itemExchange = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, orderExchange.getId()
        );
        AftersaleRecord exchangeRecord = aftersaleService.create(
                buyerId, orderExchange.getOrderNo(), itemExchange, "EXCHANGE", "尺码不合适",
                List.of(insertFileMetadata(
                        buyerId, villageOne, "AFT-EXCHANGE-1", "image/png"
                ))
        );
        aftersaleService.processExchange(adminId, exchangeRecord.getAftersaleNo(), 1, "换货出库");
        assertEquals(15, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM aftersale_outbound WHERE aftersale_no = ? AND outbound_type = 'EXCHANGE'",
                exchangeRecord.getAftersaleNo()
        ));
        BusinessException wrongRefund = assertThrows(BusinessException.class,
                () -> aftersaleService.processRefund(
                        adminId, exchangeRecord.getAftersaleNo(), new BigDecimal("1.00"), "wrong-refund"
                ));
        assertEquals(ErrorCode.CONFLICT, wrongRefund.errorCode());

        OrderRecord orderComp = createPaidOrder(2, "order-comp-1", "pay-comp-1");
        Long itemComp = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, orderComp.getId()
        );
        AftersaleRecord compRecord = aftersaleService.create(
                buyerId, orderComp.getOrderNo(), itemComp, "COMPENSATION", "部分受损",
                List.of(insertFileMetadata(
                        buyerId, villageOne, "AFT-COMP-1", "image/png"
                ))
        );
        BusinessException tooMuch = assertThrows(BusinessException.class,
                () -> aftersaleService.processCompensation(
                        adminId, compRecord.getAftersaleNo(), new BigDecimal("20.01"),
                        "MINOR", "按整件价", "协商", null, "comp-too-much"
                ));
        assertEquals(ErrorCode.CONFLICT, tooMuch.errorCode());
        BusinessException missingFields = assertThrows(BusinessException.class,
                () -> aftersaleService.processCompensation(
                        adminId, compRecord.getAftersaleNo(), new BigDecimal("5.00"),
                        null, "按整件价", "协商", null, "comp-missing"
                ));
        assertEquals(ErrorCode.BAD_REQUEST, missingFields.errorCode());

        aftersaleService.processCompensation(
                adminId, compRecord.getAftersaleNo(), new BigDecimal("5.00"),
                "MINOR", "按受损比例计算", "协商补偿5元", "买家同意", "comp-key-1"
        );
        assertEquals("COMPLETED", scalarString(
                "SELECT status FROM aftersale_case WHERE aftersale_no = ?", compRecord.getAftersaleNo()
        ));
        assertEquals("COMPENSATION", scalarString(
                "SELECT resolution_type FROM aftersale_case WHERE aftersale_no = ?", compRecord.getAftersaleNo()
        ));
        assertAmount("5.00", jdbcTemplate.queryForObject(
                "SELECT compensation_amount FROM aftersale_case WHERE aftersale_no = ?",
                BigDecimal.class, compRecord.getAftersaleNo()
        ));
        assertEquals("MINOR", scalarString(
                "SELECT problem_level FROM aftersale_case WHERE aftersale_no = ?", compRecord.getAftersaleNo()
        ));
        assertAmount("5.00", orderService.get(orderComp.getOrderNo()).getRefundedAmount());
        assertEquals("PART_REFUNDED", orderService.get(orderComp.getOrderNo()).getPaymentStatus());
        aftersaleService.processCompensation(
                adminId, compRecord.getAftersaleNo(), new BigDecimal("5.00"),
                "MINOR", "按受损比例计算", "协商补偿5元", "买家同意", "comp-key-1"
        );
        assertEquals(1, count("SELECT COUNT(*) FROM refund_order WHERE order_no = ?", orderComp.getOrderNo()));
        BusinessException compReplayNewKey = assertThrows(BusinessException.class,
                () -> aftersaleService.processCompensation(
                        adminId, compRecord.getAftersaleNo(), new BigDecimal("5.00"),
                        "MINOR", "按受损比例计算", "协商补偿5元", "买家同意", "comp-key-2"
                ));
        assertEquals(ErrorCode.CONFLICT, compReplayNewKey.errorCode());
    }
    @Test
    void aftersaleIsPerItemPermissionCheckedAndUsesPaymentRefund() {
        OrderRecord order = createPaidOrder(2, "order-aftersale-1", "pay-aftersale-1");
        Long orderItemId = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, order.getId()
        );

        BusinessException invalidType = assertThrows(BusinessException.class,
                () -> aftersaleService.create(
                        buyerId, order.getOrderNo(), orderItemId, "UNKNOWN", "破损", List.of()
                ));
        assertEquals(ErrorCode.BAD_REQUEST, invalidType.errorCode());

        BusinessException foreign = assertThrows(BusinessException.class,
                () -> aftersaleService.create(
                        otherUserId, order.getOrderNo(), orderItemId, "RETURN_REFUND", "破损", List.of()
                ));
        assertEquals(ErrorCode.BAD_REQUEST, foreign.errorCode());

        BusinessException invalidItem = assertThrows(BusinessException.class,
                () -> aftersaleService.create(
                        buyerId, order.getOrderNo(), 999999L, "RETURN_REFUND", "破损", List.of()
                ));
        assertEquals(ErrorCode.BAD_REQUEST, invalidItem.errorCode());

        AftersaleRecord record = aftersaleService.create(
                buyerId, order.getOrderNo(), orderItemId, "RETURN_REFUND", "商品破损",
                List.of(insertFileMetadata(
                        buyerId, villageOne, "AFT-REFUND-1", "image/png"
                ))
        );
        assertEquals("PENDING", record.getStatus());
        assertTrue(record.getAftersaleNo().startsWith("AFT-"));
        assertEquals(villageOne, record.getVillageId().longValue());
        assertEquals(1, count("SELECT COUNT(*) FROM aftersale_case WHERE order_no = ?", order.getOrderNo()));
        assertEquals(1, aftersaleService.listForUser(buyerId, 50).size());
        assertTrue(aftersaleService.listForUser(otherUserId, 50).isEmpty());

        assertEquals(1, aftersaleService.listForAdmin(adminId, villageOne, "PENDING", 50).size());
        long villageAftersaleManager = insertUser("USR-AFTERSALE-VILLAGE");
        grantVillage(villageAftersaleManager, villageOne, "aftersale:manage");
        assertEquals(1, aftersaleService.listForAdmin(villageAftersaleManager, villageOne, "PENDING", 50).size());
        BusinessException listNoScope = assertThrows(BusinessException.class,
                () -> aftersaleService.listForAdmin(villageAftersaleManager, villageTwo, null, 50));
        assertEquals(ErrorCode.FORBIDDEN, listNoScope.errorCode());
        BusinessException noPermission = assertThrows(BusinessException.class,
                () -> aftersaleService.processRefund(
                        buyerId, record.getAftersaleNo(), new BigDecimal("10.00"), "aftersale-refund-denied"
                ));
        assertEquals(ErrorCode.FORBIDDEN, noPermission.errorCode());

        BusinessException tooMuch = assertThrows(BusinessException.class,
                () -> aftersaleService.processRefund(
                        adminId, record.getAftersaleNo(), new BigDecimal("20.01"), "aftersale-refund-too-much"
                ));
        assertEquals(ErrorCode.CONFLICT, tooMuch.errorCode());
        assertEquals("PENDING", scalarString(
                "SELECT status FROM aftersale_case WHERE aftersale_no = ?", record.getAftersaleNo()
        ));

        aftersaleService.processRefund(
                adminId, record.getAftersaleNo(), new BigDecimal("10.00"), "aftersale-refund-1"
        );
        assertEquals("COMPLETED", scalarString(
                "SELECT status FROM aftersale_case WHERE aftersale_no = ?", record.getAftersaleNo()
        ));
        assertEquals(1, count("SELECT COUNT(*) FROM refund_order WHERE order_no = ?", order.getOrderNo()));
        assertEquals(record.getAftersaleNo(), scalarString(
                "SELECT aftersale_no FROM refund_order WHERE order_no = ?",
                order.getOrderNo()
        ));
        assertAmount("10.00", orderService.get(order.getOrderNo()).getRefundedAmount());

        aftersaleService.processRefund(
                adminId, record.getAftersaleNo(), new BigDecimal("10.00"), "aftersale-refund-1"
        );
        assertEquals(1, count("SELECT COUNT(*) FROM refund_order WHERE order_no = ?", order.getOrderNo()));

        BusinessException repeatedWithNewKey = assertThrows(BusinessException.class,
                () -> aftersaleService.processRefund(
                        adminId, record.getAftersaleNo(), new BigDecimal("10.00"), "aftersale-refund-2"
                ));
        assertEquals(ErrorCode.CONFLICT, repeatedWithNewKey.errorCode());
        assertEquals(1, count("SELECT COUNT(*) FROM refund_order WHERE order_no = ?", order.getOrderNo()));
    }

    @Test
    void aftersaleRequiresEvidenceSupportsSupplementAndWithdraw() {
        OrderRecord order = createPaidOrder(2, "order-aftersale-evidence-1", "pay-aftersale-evidence-1");
        Long itemId = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, order.getId()
        );
        BusinessException missingEvidence = assertThrows(BusinessException.class,
                () -> aftersaleService.create(
                        buyerId, order.getOrderNo(), itemId, "RETURN_REFUND", "商品破损", List.of()
                ));
        assertEquals(ErrorCode.BAD_REQUEST, missingEvidence.errorCode());
        assertEquals(0, count(
                "SELECT COUNT(*) FROM aftersale_case WHERE order_no = ?", order.getOrderNo()
        ));

        String foreignFile = insertFileMetadata(
                adminId, villageOne, "AFT-FOREIGN-EVIDENCE", "image/png"
        );
        BusinessException foreignEvidence = assertThrows(BusinessException.class,
                () -> aftersaleService.create(
                        buyerId, order.getOrderNo(), itemId, "RETURN_REFUND", "商品破损",
                        List.of(foreignFile)
                ));
        assertEquals(ErrorCode.FORBIDDEN, foreignEvidence.errorCode());

        String textFile = insertFileMetadata(
                buyerId, villageOne, "AFT-TEXT-EVIDENCE", "text/plain"
        );
        BusinessException invalidType = assertThrows(BusinessException.class,
                () -> aftersaleService.create(
                        buyerId, order.getOrderNo(), itemId, "RETURN_REFUND", "商品破损",
                        List.of(textFile)
                ));
        assertEquals(ErrorCode.BAD_REQUEST, invalidType.errorCode());

        String videoFile = insertFileMetadata(
                buyerId, villageOne, "AFT-VIDEO-EVIDENCE", "video/mp4"
        );
        BusinessException videoWithoutImage = assertThrows(BusinessException.class,
                () -> aftersaleService.create(
                        buyerId, order.getOrderNo(), itemId, "RETURN_REFUND", "商品破损",
                        List.of(videoFile)
                ));
        assertEquals(ErrorCode.BAD_REQUEST, videoWithoutImage.errorCode());

        String imageFile = insertUnscopedFileMetadata(
                buyerId, "AFT-IMAGE-EVIDENCE", "image/png"
        );
        AftersaleRecord record = aftersaleService.create(
                buyerId, order.getOrderNo(), itemId, "RETURN_REFUND", "商品破损",
                List.of(imageFile, videoFile)
        );
        assertEquals(2, record.getEvidence().size());
        assertEquals(1, record.getEvidence().stream()
                .filter(evidence -> "IMAGE".equals(evidence.getEvidenceType())).count());
        assertEquals(1, record.getEvidence().stream()
                .filter(evidence -> "VIDEO".equals(evidence.getEvidenceType())).count());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM aftersale_action WHERE aftersale_no = ? AND action_type = 'CREATE'",
                record.getAftersaleNo()
        ));
        assertEquals(villageOne, jdbcTemplate.queryForObject(
                "SELECT village_id FROM file_metadata WHERE file_no = ?",
                Long.class,
                imageFile
        ));

        long villageManager = insertUser("USR-AFTERSALE-EVIDENCE");
        grantVillage(villageManager, villageOne, "aftersale:manage");
        aftersaleEvidenceService.requestSupplement(
                villageManager, record.getAftersaleNo(), "请补充包装另一面的照片"
        );
        assertEquals("WAITING_SUPPLEMENT", scalarString(
                "SELECT status FROM aftersale_case WHERE aftersale_no = ?", record.getAftersaleNo()
        ));
        BusinessException processingBlocked = assertThrows(BusinessException.class,
                () -> aftersaleService.processRefund(
                        villageManager, record.getAftersaleNo(),
                        new BigDecimal("10.00"), "waiting-supplement-refund"
                ));
        assertEquals(ErrorCode.CONFLICT, processingBlocked.errorCode());

        String supplementFile = insertFileMetadata(
                buyerId, villageOne, "AFT-SUPPLEMENT-EVIDENCE", "image/png"
        );
        BusinessException foreignSupplement = assertThrows(BusinessException.class,
                () -> aftersaleEvidenceService.submitSupplement(
                        otherUserId, record.getAftersaleNo(), List.of(supplementFile), "越权补材"
                ));
        assertEquals(ErrorCode.NOT_FOUND, foreignSupplement.errorCode());
        assertEquals(3, aftersaleEvidenceService.submitSupplement(
                buyerId, record.getAftersaleNo(), List.of(supplementFile), "补充包装照片"
        ).size());
        assertEquals("PENDING", scalarString(
                "SELECT status FROM aftersale_case WHERE aftersale_no = ?", record.getAftersaleNo()
        ));

        aftersaleService.withdraw(buyerId, record.getAftersaleNo());
        assertEquals("REVOKED", scalarString(
                "SELECT status FROM aftersale_case WHERE aftersale_no = ?", record.getAftersaleNo()
        ));
        aftersaleService.withdraw(buyerId, record.getAftersaleNo());
        BusinessException revokedProcessing = assertThrows(BusinessException.class,
                () -> aftersaleService.processRefund(
                        villageManager, record.getAftersaleNo(),
                        new BigDecimal("10.00"), "revoked-refund"
                ));
        assertEquals(ErrorCode.CONFLICT, revokedProcessing.errorCode());
        assertEquals(4, count(
                "SELECT COUNT(*) FROM aftersale_action WHERE aftersale_no = ?",
                record.getAftersaleNo()
        ));
    }

    @Test
    void aftersaleDuplicateEvidenceRequiresManualReviewAndBlocksRepeatCompensation() {
        OrderRecord order = createPaidOrder(1, "order-aftersale-risk-1", "pay-aftersale-risk-1");
        Long itemId = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, order.getId()
        );
        String sharedSha = "d".repeat(64);
        String imageFile = insertFileMetadataWithSha(
                buyerId, villageOne, "AFT-RISK-SHARED", "image/png", sharedSha
        );
        AftersaleRecord withdrawn = aftersaleService.create(
                buyerId, order.getOrderNo(), itemId, "REISSUE", "少发1件", List.of(imageFile)
        );
        aftersaleService.withdraw(buyerId, withdrawn.getAftersaleNo());

        AftersaleRecord suspected = aftersaleService.create(
                buyerId, order.getOrderNo(), itemId, "REISSUE", "再次反馈少发", List.of(imageFile)
        );
        assertEquals("SUSPECTED", scalarString(
                "SELECT duplicate_risk_status FROM aftersale_case WHERE aftersale_no = ?",
                suspected.getAftersaleNo()
        ));
        assertEquals("SUSPECTED", scalarString(
                "SELECT duplicate_status FROM aftersale_evidence WHERE aftersale_no = ?",
                suspected.getAftersaleNo()
        ));
        BusinessException blockedByRisk = assertThrows(BusinessException.class,
                () -> aftersaleService.processReissue(
                        adminId, suspected.getAftersaleNo(), 1, "待核查"
                ));
        assertEquals(ErrorCode.CONFLICT, blockedByRisk.errorCode());
        BusinessException riskWithoutReason = assertThrows(BusinessException.class,
                () -> aftersaleEvidenceService.reviewDuplicateRisk(
                        adminId, suspected.getAftersaleNo(), "CLEAR_DUPLICATE", null
                ));
        assertEquals(ErrorCode.BAD_REQUEST, riskWithoutReason.errorCode());
        aftersaleEvidenceService.reviewDuplicateRisk(
                adminId, suspected.getAftersaleNo(), "CLEAR_DUPLICATE", "核实为同一次实拍"
        );
        assertEquals("CLEARED", scalarString(
                "SELECT duplicate_risk_status FROM aftersale_case WHERE aftersale_no = ?",
                suspected.getAftersaleNo()
        ));
        aftersaleService.processReissue(
                adminId, suspected.getAftersaleNo(), 1, "人工排除重复风险后补发"
        );
        assertEquals("COMPLETED", scalarString(
                "SELECT status FROM aftersale_case WHERE aftersale_no = ?", suspected.getAftersaleNo()
        ));

        AftersaleRecord confirmedDuplicate = aftersaleService.create(
                buyerId, order.getOrderNo(), itemId, "REISSUE", "第三次使用同图", List.of(imageFile)
        );
        aftersaleEvidenceService.reviewDuplicateRisk(
                adminId, confirmedDuplicate.getAftersaleNo(), "CONFIRM_DUPLICATE", "确认复用历史凭证"
        );
        assertEquals("REJECTED", scalarString(
                "SELECT status FROM aftersale_case WHERE aftersale_no = ?",
                confirmedDuplicate.getAftersaleNo()
        ));
        BusinessException rejectedProcessing = assertThrows(BusinessException.class,
                () -> aftersaleService.processReissue(
                        adminId, confirmedDuplicate.getAftersaleNo(), 1, "不应处理"
                ));
        assertEquals(ErrorCode.CONFLICT, rejectedProcessing.errorCode());

        OrderRecord compensationOrder = createPaidOrder(
                1, "order-aftersale-comp-repeat", "pay-aftersale-comp-repeat"
        );
        Long compensationItem = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?",
                Long.class, compensationOrder.getId()
        );
        AftersaleRecord compensation = aftersaleService.create(
                buyerId, compensationOrder.getOrderNo(), compensationItem, "COMPENSATION", "部分受损",
                List.of(insertFileMetadata(
                        buyerId, villageOne, "AFT-COMP-REPEAT-1", "image/png"
                ))
        );
        aftersaleService.processCompensation(
                adminId, compensation.getAftersaleNo(), new BigDecimal("5.00"),
                "MINOR", "按受损部分计算", "协商补偿5元", null, "aftersale-repeat-comp-1"
        );
        BusinessException repeatCompensation = assertThrows(BusinessException.class,
                () -> aftersaleService.create(
                        buyerId, compensationOrder.getOrderNo(), compensationItem,
                        "COMPENSATION", "再次申请补偿",
                        List.of(insertFileMetadata(
                                buyerId, villageOne, "AFT-COMP-REPEAT-2", "image/png"
                        ))
                ));
        assertEquals(ErrorCode.CONFLICT, repeatCompensation.errorCode());
    }

    @Test
    void aftersaleEvidenceCanBeWaivedForLegacyCaseAndResultCanBeDisputed() {
        OrderRecord order = createPaidOrder(1, "order-aftersale-waive", "pay-aftersale-waive");
        Long itemId = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, order.getId()
        );
        String legacyNo = "AFT-LEGACY-EVIDENCE";
        jdbcTemplate.update("""
                INSERT INTO aftersale_case(
                    aftersale_no, order_no, order_item_id, village_id, user_id,
                    aftersale_type, reason, status
                ) VALUES (?, ?, ?, ?, ?, 'RETURN_REFUND', '历史纸质申请', 'PENDING')
                """, legacyNo, order.getOrderNo(), itemId, villageOne, buyerId);
        long villageManager = insertUser("USR-AFTERSALE-WAIVE");
        grantVillage(villageManager, villageOne, "aftersale:manage");
        BusinessException noProof = assertThrows(BusinessException.class,
                () -> aftersaleService.processRefund(
                        villageManager, legacyNo, new BigDecimal("5.00"), "legacy-no-proof"
                ));
        assertEquals(ErrorCode.CONFLICT, noProof.errorCode());
        BusinessException waiveNoReason = assertThrows(BusinessException.class,
                () -> aftersaleEvidenceService.waiveEvidence(villageManager, legacyNo, null));
        assertEquals(ErrorCode.BAD_REQUEST, waiveNoReason.errorCode());
        aftersaleEvidenceService.waiveEvidence(
                villageManager, legacyNo, "历史纸质申请无法补传电子图片"
        );
        assertEquals(1, scalarInt(
                "SELECT evidence_exempt FROM aftersale_case WHERE aftersale_no = ?", legacyNo
        ));
        aftersaleService.processRefund(
                villageManager, legacyNo, new BigDecimal("5.00"), "legacy-waived-refund"
        );

        BusinessException disputeWithoutImage = assertThrows(BusinessException.class,
                () -> aftersaleEvidenceService.disputeResult(
                        buyerId, legacyNo, "补偿金额有异议", List.of()
                ));
        assertEquals(ErrorCode.BAD_REQUEST, disputeWithoutImage.errorCode());
        String disputeImage = insertFileMetadata(
                buyerId, villageOne, "AFT-DISPUTE-IMAGE", "image/png"
        );
        aftersaleEvidenceService.disputeResult(
                buyerId, legacyNo, "退款金额与实际损失不一致", List.of(disputeImage)
        );
        assertEquals("OPEN", scalarString(
                "SELECT dispute_status FROM aftersale_case WHERE aftersale_no = ?", legacyNo
        ));
        BusinessException confirmAfterDispute = assertThrows(BusinessException.class,
                () -> aftersaleService.confirmResult(buyerId, legacyNo));
        assertEquals(ErrorCode.CONFLICT, confirmAfterDispute.errorCode());
    }

    @Test
    void logisticsSupportsMultiplePackagesExceptionsAndUrges() {
        OrderRecord order = createPaidOrder(1, "order-log-ops-1", "pay-log-ops-1");
        String pkgOne = logisticsService.createPackage(adminId, order.getOrderNo(), "SF", "SF-OPS-1");
        String pkgTwo = logisticsService.createPackage(adminId, order.getOrderNo(), "YTO", "YT-OPS-2");
        assertEquals(2, logisticsService.listPackagesForUser(buyerId, order.getOrderNo()).size());
        assertEquals(2, logisticsService.listPackagesForAdmin(adminId, order.getOrderNo()).size());
        assertEquals("SHIPPED", orderService.get(order.getOrderNo()).getDeliveryStatus());

        BusinessException refreshError = assertThrows(BusinessException.class,
                () -> logisticsService.refreshForAdmin(adminId, pkgOne));
        assertEquals(ErrorCode.CONFLICT, refreshError.errorCode());
        var exceptions = logisticsService.listExceptions(adminId, villageOne, "OPEN", 50);
        assertEquals(1, exceptions.size());
        assertEquals("TRACKING_QUERY_FAILED", exceptions.get(0).getExceptionType());
        assertThrows(BusinessException.class,
                () -> logisticsService.refreshForAdmin(adminId, pkgOne));
        assertEquals(1, logisticsService.listExceptions(adminId, villageOne, "OPEN", 50).size());

        var reported = logisticsService.reportException(
                adminId, order.getOrderNo(), pkgTwo, "DAMAGED", "外包装破损"
        );
        assertEquals("OPEN", reported.getStatus());
        assertEquals(2, logisticsService.listExceptions(adminId, villageOne, "OPEN", 50).size());
        BusinessException buyerReportDenied = assertThrows(BusinessException.class,
                () -> logisticsService.reportException(
                        buyerId, order.getOrderNo(), pkgTwo, "DAMAGED", "越权登记"
                ));
        assertEquals(ErrorCode.FORBIDDEN, buyerReportDenied.errorCode());
        BusinessException wrongPackage = assertThrows(BusinessException.class,
                () -> logisticsService.reportException(
                        adminId, order.getOrderNo(), "PKG-NOT-EXIST", "DAMAGED", "错误包裹"
                ));
        assertEquals(ErrorCode.BAD_REQUEST, wrongPackage.errorCode());

        var resolved = logisticsService.resolveException(
                adminId, exceptions.get(0).getExceptionNo(), "已联系快递核实"
        );
        assertEquals("RESOLVED", resolved.getStatus());
        assertEquals(1, logisticsService.listExceptions(adminId, villageOne, "OPEN", 50).size());
        BusinessException resolveAgain = assertThrows(BusinessException.class,
                () -> logisticsService.resolveException(
                        adminId, exceptions.get(0).getExceptionNo(), "重复处理"
                ));
        assertEquals(ErrorCode.CONFLICT, resolveAgain.errorCode());

        jdbcTemplate.update("""
                INSERT INTO sys_config(
                    scope_type, scope_id, config_key, config_type,
                    config_value, version, status, updated_by
                ) VALUES (
                    'PLATFORM', 0, 'logistics.urge_interval_minutes', 'NUMBER',
                    '10', 1, 'ACTIVE', ?
                )
                """, adminId);
        var logisticsStatus = logisticsConfigurationService.status(adminId, villageOne);
        assertEquals("unavailable", logisticsStatus.provider());
        assertFalse(logisticsStatus.providerEnabled());
        assertTrue(logisticsStatus.productionActivationBlocked());
        assertEquals("GAP-015", logisticsStatus.gapCode());
        assertTrue(logisticsStatus.urgeIntervalConfigured());
        assertEquals(10, logisticsStatus.urgeIntervalMinutes());
        BusinessException statusDenied = assertThrows(BusinessException.class,
                () -> logisticsConfigurationService.status(buyerId, villageOne));
        assertEquals(ErrorCode.FORBIDDEN, statusDenied.errorCode());

        var urge = logisticsService.createUrge(buyerId, order.getOrderNo(), pkgOne);
        assertEquals("PENDING", urge.getStatus());
        assertEquals("CREATED", urge.getLogisticsStatus());
        BusinessException tooSoon = assertThrows(BusinessException.class,
                () -> logisticsService.createUrge(
                        buyerId, order.getOrderNo(), pkgTwo
                ));
        assertEquals(ErrorCode.CONFLICT, tooSoon.errorCode());
        assertTrue(tooSoon.getMessage().contains("催件过于频繁"));
        BusinessException foreignUrge = assertThrows(BusinessException.class,
                () -> logisticsService.createUrge(otherUserId, order.getOrderNo(), pkgOne));
        assertEquals(ErrorCode.NOT_FOUND, foreignUrge.errorCode());
        var urges = logisticsService.listUrges(adminId, villageOne, "PENDING", 50);
        assertEquals(1, urges.size());
        var handled = logisticsService.handleUrge(adminId, urge.getUrgeNo(), "已催促快递");
        assertEquals("HANDLED", handled.getStatus());
        BusinessException handleAgain = assertThrows(BusinessException.class,
                () -> logisticsService.handleUrge(adminId, urge.getUrgeNo(), "重复处理"));
        assertEquals(ErrorCode.CONFLICT, handleAgain.errorCode());
        BusinessException buyerUrgeList = assertThrows(BusinessException.class,
                () -> logisticsService.listUrges(buyerId, villageOne, null, 50));
        assertEquals(ErrorCode.FORBIDDEN, buyerUrgeList.errorCode());
    }
    @Test
    void logisticsRequiresPermissionAndDoesNotFabricateTracking() {
        OrderRecord order = createOrder(1, "order-logistics-1");
        BusinessException noPermission = assertThrows(BusinessException.class,
                () -> logisticsService.createPackage(buyerId, order.getOrderNo(), "SF", "SF123456789"));
        assertEquals(ErrorCode.FORBIDDEN, noPermission.errorCode());

        String packageNo = logisticsService.createPackage(adminId, order.getOrderNo(), "SF", "SF123456789");
        assertTrue(packageNo.startsWith("PKG-"));
        assertEquals("CREATED", scalarString(
                "SELECT status FROM shipment_package WHERE package_no = ?", packageNo
        ));

        var packages = logisticsService.listPackagesForUser(buyerId, order.getOrderNo());
        assertEquals(1, packages.size());
        assertEquals("SF123456789", packages.get(0).trackingNo());
        assertTrue(packages.get(0).tracking().isEmpty());
        BusinessException foreignPackages = assertThrows(BusinessException.class,
                () -> logisticsService.listPackagesForUser(otherUserId, order.getOrderNo()));
        assertEquals(ErrorCode.NOT_FOUND, foreignPackages.errorCode());
        BusinessException buyerAdminPackages = assertThrows(BusinessException.class,
                () -> logisticsService.listPackagesForAdmin(buyerId, order.getOrderNo()));
        assertEquals(ErrorCode.FORBIDDEN, buyerAdminPackages.errorCode());
        assertEquals(1, logisticsService.listPackagesForAdmin(adminId, order.getOrderNo()).size());
        BusinessException error = assertThrows(BusinessException.class,
                () -> logisticsService.refresh(packageNo, "SF", "SF123456789"));
        assertEquals(ErrorCode.CONFLICT, error.errorCode());
        assertEquals("物流查询服务尚未配置", error.getMessage());
        assertEquals(0, count("SELECT COUNT(*) FROM logistics_tracking WHERE package_no = ?", packageNo));
        packageMapper.tracking(packageNo, "IN_TRANSIT", "包裹运输中", "a".repeat(64));
        packageMapper.tracking(packageNo, "IN_TRANSIT", "包裹运输中", "a".repeat(64));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM logistics_tracking WHERE package_no = ?", packageNo
        ));
        assertEquals("CREATED", scalarString(
                "SELECT status FROM shipment_package WHERE package_no = ?", packageNo
        ));

        var firstUrge = logisticsService.createUrge(
                buyerId, order.getOrderNo(), packageNo
        );
        var secondUrge = logisticsService.createUrge(
                buyerId, order.getOrderNo(), packageNo
        );
        assertEquals("PENDING", firstUrge.getStatus());
        assertEquals("PENDING", secondUrge.getStatus());
    }
    @Test
    void pendingOrderCancelReleasesStockAndPaidOrderIsNotCancelled() {
        OrderRecord pending = createOrder(2, "order-cancel-1");
        orderService.cancelForUser(buyerId, pending.getOrderNo(), "用户取消");
        assertEquals("CANCELLED", orderService.get(pending.getOrderNo()).getOrderStatus());
        assertEquals(20, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(0, scalarInt("SELECT reserved_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM order_status_history WHERE order_id = ? AND event_type = 'CANCEL'",
                pending.getId()
        ));

        orderService.cancelForUser(buyerId, pending.getOrderNo(), "重复取消");
        assertEquals(20, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM order_status_history WHERE order_id = ? AND event_type = 'CANCEL'",
                pending.getId()
        ));

        OrderRecord paid = createPaidOrder(1, "order-cancel-paid", "pay-cancel-paid");
        orderService.cancelForUser(buyerId, paid.getOrderNo(), "超时核实路径");
        assertEquals("PAID", orderService.get(paid.getOrderNo()).getOrderStatus());
        assertEquals(1, scalarInt("SELECT sold_quantity FROM inventory_stock WHERE product_id = ?", productA));
        assertEquals(19, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));

        OrderRecord latePaymentOrder = createOrder(1, "order-cancel-late-payment");
        Map<String, String> latePayment = paymentService.createPayment(
                buyerId, latePaymentOrder.getOrderNo(), "pay-late-after-cancel"
        );
        orderService.cancelForUser(buyerId, latePaymentOrder.getOrderNo(), "支付前取消");
        paymentService.callback(
                latePayment.get("channelTransactionNo") + "|" + latePayment.get("amount") + "|SUCCESS",
                "sandbox-valid"
        );
        OrderRecord lateState = orderService.get(latePaymentOrder.getOrderNo());
        assertEquals("CANCELLED", lateState.getOrderStatus());
        assertEquals("UNPAID", lateState.getPaymentStatus());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM payment_exception WHERE order_no = ? "
                        + "AND exception_type = 'LATE_PAYMENT_SUCCESS' AND status = 'OPEN'",
                latePaymentOrder.getOrderNo()
        ));
    }

    @Test
    void paidCancellationNeedsVillageDecisionAndRestoresStock() {
        long villageManager = insertUser("USR-CANCEL-MANAGER");
        grantVillage(villageManager, villageOne, "order:manage", "order:read", "logistics:manage");
        OrderRecord paid = createPaidOrder(1, "paid-cancel-1", "paid-cancel-pay-1");

        OrderCancellationRequestRecord request = cancellationService.request(
                buyerId, paid.getOrderNo(), "cancel-req-key-1", "不需要了"
        );
        assertEquals("PENDING", request.status());
        assertEquals(request.requestNo(), cancellationService.request(
                buyerId, paid.getOrderNo(), "cancel-req-key-1", "不需要了"
        ).requestNo());
        BusinessException secondPending = assertThrows(BusinessException.class,
                () -> cancellationService.request(
                        buyerId, paid.getOrderNo(), "cancel-req-key-2", "重复申请"
                ));
        assertEquals(ErrorCode.CONFLICT, secondPending.errorCode());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM order_cancellation_request WHERE order_no = ?",
                paid.getOrderNo()
        ));

        BusinessException foreignRequest = assertThrows(BusinessException.class,
                () -> cancellationService.request(
                        otherUserId, paid.getOrderNo(), "cancel-foreign", "越权"
                ));
        assertEquals(ErrorCode.NOT_FOUND, foreignRequest.errorCode());
        BusinessException shipBlocked = assertThrows(BusinessException.class,
                () -> logisticsService.createPackage(
                        villageManager, paid.getOrderNo(), "SF", "SF-CANCEL-BLOCK"
                ));
        assertEquals(ErrorCode.CONFLICT, shipBlocked.errorCode());
        assertEquals(0, count(
                "SELECT COUNT(*) FROM shipment_package WHERE order_no = ?", paid.getOrderNo()
        ));

        List<OrderCancellationRequestRecord> managerList = cancellationService.listForAdmin(
                villageManager, null, "PENDING", 50
        );
        assertEquals(1, managerList.size());
        BusinessException noPermission = assertThrows(BusinessException.class,
                () -> cancellationService.decide(
                        otherUserId, request.requestNo(),
                        OrderCancellationService.Decision.REJECT, "无权处理"
                ));
        assertEquals(ErrorCode.FORBIDDEN, noPermission.errorCode());
        BusinessException blankNote = assertThrows(BusinessException.class,
                () -> cancellationService.decide(
                        villageManager, request.requestNo(),
                        OrderCancellationService.Decision.REJECT, " "
                ));
        assertEquals(ErrorCode.BAD_REQUEST, blankNote.errorCode());

        OrderCancellationRequestRecord rejected = cancellationService.decide(
                villageManager, request.requestNo(),
                OrderCancellationService.Decision.REJECT, "已安排发货"
        );
        assertEquals("REJECTED", rejected.status());
        assertEquals(villageManager, rejected.handledBy());
        assertEquals("PAID", orderService.get(paid.getOrderNo()).getOrderStatus());
        assertEquals(1, scalarInt(
                "SELECT sold_quantity FROM inventory_stock WHERE product_id = ?", productA
        ));

        OrderCancellationRequestRecord second = cancellationService.request(
                buyerId, paid.getOrderNo(), "cancel-req-key-3", "确认取消"
        );
        OrderCancellationRequestRecord approved = cancellationService.decide(
                villageManager, second.requestNo(),
                OrderCancellationService.Decision.APPROVE, "同意取消并原路退款"
        );
        assertEquals("APPROVED", approved.status());
        OrderRecord cancelled = orderService.get(paid.getOrderNo());
        assertEquals("CANCELLED", cancelled.getOrderStatus());
        assertEquals("REFUNDED", cancelled.getPaymentStatus());
        assertAmount("16.00", cancelled.getRefundedAmount());
        assertEquals(20, scalarInt(
                "SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA
        ));
        assertEquals(0, scalarInt(
                "SELECT sold_quantity FROM inventory_stock WHERE product_id = ?", productA
        ));
        assertEquals("RELEASED", scalarString(
                "SELECT status FROM inventory_reservation WHERE order_no = ?", paid.getOrderNo()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM refund_order WHERE order_no = ?", paid.getOrderNo()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM inventory_ledger WHERE business_no = ? "
                        + "AND change_type = 'CANCEL_RESTORE'",
                paid.getOrderNo()
        ));
        assertEquals(2, count(
                "SELECT COUNT(*) FROM order_status_history WHERE order_id = ? "
                        + "AND event_type = 'CANCEL_REQUESTED'",
                paid.getId()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM order_status_history WHERE order_id = ? "
                        + "AND event_type = 'CANCEL_REJECTED'",
                paid.getId()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM order_status_history WHERE order_id = ? "
                        + "AND event_type = 'PAID_CANCEL'",
                paid.getId()
        ));
        BusinessException duplicateDecision = assertThrows(BusinessException.class,
                () -> cancellationService.decide(
                        villageManager, second.requestNo(),
                        OrderCancellationService.Decision.APPROVE, "重复同意"
                ));
        assertEquals(ErrorCode.CONFLICT, duplicateDecision.errorCode());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM refund_order WHERE order_no = ?", paid.getOrderNo()
        ));
    }

    @Test
    void paidAddressAssistanceRecordsSnapshotsAndBlocksAfterShipment() {
        long villageManager = insertUser("USR-ADDRESS-MANAGER");
        grantVillage(villageManager, villageOne, "order:manage", "logistics:manage");
        OrderRecord paid = createPaidOrder(1, "paid-address-1", "paid-address-pay-1");
        OrderContact changedContact = new OrderContact(
                "新收货人", "13900000009", "广东省", "梅州市", "平远县", "东石镇新地址9号"
        );

        OrderAddressChangeRecord change = orderAddressService.changeAddress(
                villageManager,
                paid.getOrderNo(),
                null,
                changedContact,
                "消费者电话申请改址"
        );
        assertEquals("广东省梅州市平远县东石镇1号", change.previousAddress());
        assertEquals("广东省梅州市平远县东石镇新地址9号", change.newAddress());
        assertEquals(villageManager, change.operatorUserId());
        assertEquals("消费者电话申请改址", change.reason());
        assertEquals("新收货人", scalarString(
                "SELECT receiver_name FROM sales_order WHERE order_no = ?", paid.getOrderNo()
        ));
        assertEquals("平远县", scalarString(
                "SELECT receiver_district FROM sales_order WHERE order_no = ?", paid.getOrderNo()
        ));
        assertEquals("广东省梅州市平远县东石镇新地址9号", scalarString(
                "SELECT receiver_address FROM sales_order WHERE order_no = ?", paid.getOrderNo()
        ));
        assertEquals(1, orderAddressService.listForUser(buyerId, paid.getOrderNo()).size());
        assertEquals(1, orderAddressService.listForAdmin(
                villageManager, paid.getOrderNo()
        ).size());
        BusinessException listDenied = assertThrows(BusinessException.class,
                () -> orderAddressService.listForAdmin(otherUserId, paid.getOrderNo()));
        assertEquals(ErrorCode.FORBIDDEN, listDenied.errorCode());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM order_status_history WHERE order_id = ? "
                        + "AND event_type = 'ADDRESS_CHANGED'",
                paid.getId()
        ));

        logisticsService.createPackage(
                villageManager, paid.getOrderNo(), "SF", "SF-ADDRESS-SHIPPED"
        );
        BusinessException shipped = assertThrows(BusinessException.class,
                () -> orderAddressService.changeAddress(
                        villageManager,
                        paid.getOrderNo(),
                        null,
                        new OrderContact(
                                "再次修改", "13900000008",
                                "广东省", "梅州市", "平远县", "发货后不可修改"
                        ),
                        "发货后尝试修改"
                ));
        assertEquals(ErrorCode.CONFLICT, shipped.errorCode());
        assertEquals("新收货人", scalarString(
                "SELECT receiver_name FROM sales_order WHERE order_no = ?", paid.getOrderNo()
        ));
        assertEquals(1, orderAddressService.listForUser(buyerId, paid.getOrderNo()).size());
    }

    @Test
    void orderReadAndCancelAreRestrictedToOwner() {
        OrderRecord order = createOrder(1, "order-owner-scope");

        BusinessException foreignRead = assertThrows(BusinessException.class,
                () -> orderService.getForUser(otherUserId, order.getOrderNo()));
        assertEquals(ErrorCode.NOT_FOUND, foreignRead.errorCode());

        BusinessException foreignCancel = assertThrows(BusinessException.class,
                () -> orderService.cancelForUser(otherUserId, order.getOrderNo(), "越权取消"));
        assertEquals(ErrorCode.NOT_FOUND, foreignCancel.errorCode());
        assertEquals("PENDING_PAYMENT", orderService.get(order.getOrderNo()).getOrderStatus());
        assertEquals(19, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));

        BusinessException buyerAdminRead = assertThrows(BusinessException.class,
                () -> orderService.getForAdmin(buyerId, order.getOrderNo()));
        assertEquals(ErrorCode.FORBIDDEN, buyerAdminRead.errorCode());
        assertEquals(order.getOrderNo(), orderService.getForAdmin(adminId, order.getOrderNo()).getOrderNo());
        orderService.getForUser(buyerId, order.getOrderNo());
        orderService.cancelForUser(buyerId, order.getOrderNo(), "用户取消");
        assertEquals("CANCELLED", orderService.get(order.getOrderNo()).getOrderStatus());
        assertEquals(20, scalarInt("SELECT available_quantity FROM inventory_stock WHERE product_id = ?", productA));
    }    @Test
    void paymentRecoveryHandlesDelayedSuccessClosedChannelAndLateCallbackException() {
        OrderRecord orderOne = createOrder(2, "order-recover-1");
        Map<String, String> payOne = paymentService.createPayment(buyerId, orderOne.getOrderNo(), "pay-recover-1");
        expirePlan(payOne.get("paymentPlanNo"));
        paymentGateway.verifyCallback(payOne.get("channelTransactionNo") + "|26.00|SUCCESS", "sandbox-valid");
        var recovered = paymentRecoveryService.verifyExpiredPayment(payOne.get("paymentPlanNo"));
        assertEquals(PaymentRecoveryService.RecoveryState.RECOVERED, recovered.state());
        assertEquals("PAID", orderService.get(orderOne.getOrderNo()).getPaymentStatus());
        assertEquals(2, scalarInt("SELECT sold_quantity FROM inventory_stock WHERE product_id = ?", productA));

        OrderRecord orderTwo = createOrder(1, "order-recover-2");
        Map<String, String> payTwo = paymentService.createPayment(buyerId, orderTwo.getOrderNo(), "pay-recover-2");
        expirePlan(payTwo.get("paymentPlanNo"));
        assertTrue(paymentGateway.close(orderTwo.getOrderNo(), payTwo.get("channelTransactionNo")).success());
        var closed = paymentRecoveryService.verifyExpiredPayment(payTwo.get("paymentPlanNo"));
        assertEquals(PaymentRecoveryService.RecoveryState.CLOSED, closed.state());
        assertEquals(
                2,
                sandboxPaymentGateway.queryCount(
                        payTwo.get("channelTransactionNo")
                )
        );
        assertEquals("CANCELLED", orderService.get(orderTwo.getOrderNo()).getOrderStatus());
        assertEquals("CLOSED", scalarString(
                "SELECT status FROM payment_plan WHERE payment_plan_no = ?", payTwo.get("paymentPlanNo")
        ));

        paymentService.callback(payTwo.get("channelTransactionNo") + "|16.00|SUCCESS", "sandbox-valid");
        assertEquals("CANCELLED", orderService.get(orderTwo.getOrderNo()).getOrderStatus());
        var openExceptions = paymentRecoveryService.listExceptions(adminId, "OPEN", 50);
        var lateException = openExceptions.stream()
                .filter(exception -> orderTwo.getOrderNo().equals(exception.getOrderNo()))
                .findFirst()
                .orElseThrow();
        assertEquals("LATE_PAYMENT_SUCCESS", lateException.getExceptionType());
        BusinessException buyerDenied = assertThrows(BusinessException.class,
                () -> paymentRecoveryService.listExceptions(buyerId, "OPEN", 50));
        assertEquals(ErrorCode.FORBIDDEN, buyerDenied.errorCode());
        paymentRecoveryService.resolveException(adminId, lateException.getExceptionNo(), "人工核对完成");
        assertEquals(0, paymentRecoveryService.listExceptions(adminId, "OPEN", 50).size());
        assertEquals(1, paymentRecoveryService.listExceptions(adminId, "RESOLVED", 50).size());

        OrderRecord orderThree = createOrder(1, "order-recover-3");
        Map<String, String> payThree = paymentService.createPayment(buyerId, orderThree.getOrderNo(), "pay-recover-3");
        expirePlan(payThree.get("paymentPlanNo"));
        var pending = paymentRecoveryService.verifyExpiredPayment(payThree.get("paymentPlanNo"));
        assertEquals(PaymentRecoveryService.RecoveryState.PENDING, pending.state());
        assertEquals("PENDING_PAYMENT", orderService.get(orderThree.getOrderNo()).getOrderStatus());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM inventory_reservation WHERE order_no = ? AND status = 'LOCKED'",
                orderThree.getOrderNo()
        ));

        BusinessException recoverDenied = assertThrows(BusinessException.class,
                () -> paymentRecoveryService.verifyExpiredPayments(buyerId, 100, "越权核实"));
        assertEquals(ErrorCode.FORBIDDEN, recoverDenied.errorCode());
        var summary = paymentRecoveryService.verifyExpiredPayments(
                adminId, 100, "核实超时支付"
        );
        assertEquals(1, summary.checked());
        assertEquals(1, summary.pending());
    }

    @Test
    void merchantMetadataIsDraftOnlyAndPaymentCompositionIsQueryable() {
        var first = paymentMerchantService.registerDraft(
                adminId,
                new PaymentMerchantService.MerchantCommand(
                        "WECHAT",
                        "SERVICE_PROVIDER",
                        "SP-001",
                        "MCH-001",
                        "SUB-001",
                        "wx-app-001",
                        "东石村经营主体",
                        "VILLAGE",
                        villageOne,
                        "vault://payment/dongshi/wechat-v1",
                        "v1",
                        null,
                        "登记首个商户草稿"
                )
        );
        assertEquals("DRAFT", first.status());
        assertEquals(1, first.version());
        assertEquals("vault://payment/dongshi/wechat-v1", first.credentialRef());
        var second = paymentMerchantService.registerDraft(
                adminId,
                new PaymentMerchantService.MerchantCommand(
                        "WECHAT",
                        "SERVICE_PROVIDER",
                        "SP-001",
                        "MCH-001",
                        "SUB-001",
                        "wx-app-001",
                        "东石村经营主体",
                        "VILLAGE",
                        villageOne,
                        "vault://payment/dongshi/wechat-v2",
                        "v2",
                        null,
                        "登记第二个商户草稿"
                )
        );
        assertEquals(2, second.version());
        assertEquals("DRAFT", second.status());
        assertEquals(2, paymentMerchantService.list(adminId, villageOne).size());
        BusinessException buyerDenied = assertThrows(BusinessException.class,
                () -> paymentMerchantService.list(buyerId, villageOne));
        assertEquals(ErrorCode.FORBIDDEN, buyerDenied.errorCode());
        BusinessException missingSubMerchant = assertThrows(BusinessException.class,
                () -> paymentMerchantService.registerDraft(
                        adminId,
                        new PaymentMerchantService.MerchantCommand(
                                "WECHAT", "SERVICE_PROVIDER", "SP-001", null,
                                " ", "wx-app-001", "东石村经营主体",
                                "VILLAGE", villageOne, "vault://ref", "v1", null,
                                "无效商户草稿测试"
                        )
                ));
        assertEquals(ErrorCode.BAD_REQUEST, missingSubMerchant.errorCode());

        var configStatus = paymentConfigurationService.status(adminId);
        assertEquals(2, configStatus.merchantConfigCount());
        assertTrue(configStatus.realMerchantActivationBlocked());
        assertFalse(configStatus.realPaymentEnabled());

        OrderRecord order = createOrder(2, "order-payment-composition");
        Map<String, String> created = paymentService.createPayment(
                buyerId, order.getOrderNo(), "pay-composition-key"
        );
        String planNo = created.get("paymentPlanNo");
        assertEquals("SANDBOX-MERCHANT", created.get("merchantConfigNo"));
        assertEquals("26.00", created.get("wechatAmount"));
        assertEquals("0.00", created.get("virtualCurrencyAmount"));
        assertEquals("SANDBOX-MERCHANT", scalarString(
                "SELECT merchant_config_no FROM payment_plan WHERE payment_plan_no = ?",
                planNo
        ));

        var buyerPlan = paymentPlanQueryService.getForUser(buyerId, planNo);
        assertEquals(1, buyerPlan.components().size());
        assertEquals("WECHAT", buyerPlan.components().get(0).channelType());
        assertAmount("26.00", buyerPlan.components().get(0).amount());
        assertEquals("PENDING", buyerPlan.components().get(0).status());
        assertEquals(1, paymentPlanQueryService.getForAdmin(adminId, planNo).components().size());
        BusinessException foreignPlan = assertThrows(BusinessException.class,
                () -> paymentPlanQueryService.getForUser(otherUserId, planNo));
        assertEquals(ErrorCode.NOT_FOUND, foreignPlan.errorCode());

        paymentService.callback(
                created.get("channelTransactionNo") + "|26.00|SUCCESS",
                "sandbox-valid"
        );
        assertEquals("SUCCESS", paymentPlanQueryService.getForUser(
                buyerId, planNo
        ).components().get(0).status());
    }

    @Test
    void paymentConfigurationStatusIsReadOnlyAndPermissionControlled() {
        var status = paymentConfigurationService.status(adminId);
        assertEquals("sandbox", status.provider());
        assertTrue(status.channelConfigured());
        assertFalse(status.realPaymentEnabled());
        assertEquals("GAP-006", status.gapCode());
        assertTrue(status.message().contains("真实支付未接入"));

        BusinessException denied = assertThrows(BusinessException.class,
                () -> paymentConfigurationService.status(buyerId));
        assertEquals(ErrorCode.FORBIDDEN, denied.errorCode());
    }

    @Test
    void paymentPermissionsAreSeparatedAndSensitiveActionsAreAudited() {
        OrderRecord order = createPaidOrder(1, "order-payment-permission", "pay-payment-permission");
        long technicalUserId = insertUser("USR-PAYMENT-TECH");
        grantPlatformPermissions(
                technicalUserId,
                "PAYMENT_TECH_ROLE",
                "payment:read",
                "payment:config:manage"
        );

        var merchant = paymentMerchantService.registerDraft(
                technicalUserId,
                new PaymentMerchantService.MerchantCommand(
                        "WECHAT",
                        "SERVICE_PROVIDER",
                        "SP-TECH",
                        "MCH-TECH",
                        "SUB-TECH",
                        "wx-technical-app",
                        "东石村技术维护主体",
                        "VILLAGE",
                        villageOne,
                        "vault://payment/technical-draft",
                        "v1",
                        null,
                        "技术维护登记商户草稿"
                )
        );
        assertEquals("DRAFT", merchant.status());
        assertEquals(1, count(
                """
                SELECT COUNT(*) FROM audit_event
                WHERE operator_user_id = ? AND action_code = 'REGISTER_MERCHANT_DRAFT'
                  AND object_id = ? AND reason = '技术维护登记商户草稿'
                """,
                technicalUserId,
                merchant.merchantConfigNo()
        ));
        assertEquals("sandbox", paymentConfigurationService.status(technicalUserId).provider());

        jdbcTemplate.update("""
                INSERT INTO payment_exception(
                    exception_no, order_no, exception_type, payload, status
                ) VALUES (
                    'PEX-PERMISSION-TEST', ?, 'LATE_PAYMENT_SUCCESS',
                    '渠道成功但订单状态需人工核对', 'OPEN'
                )
                """, order.getOrderNo());
        assertEquals(1, paymentRecoveryService.listExceptions(
                technicalUserId, "OPEN", 50
        ).size());

        BusinessException recoveryDenied = assertThrows(BusinessException.class,
                () -> paymentRecoveryService.verifyExpiredPayments(
                        technicalUserId, 100, "技术维护越权核实"
                ));
        assertEquals(ErrorCode.FORBIDDEN, recoveryDenied.errorCode());
        BusinessException resolveDenied = assertThrows(BusinessException.class,
                () -> paymentRecoveryService.resolveException(
                        technicalUserId, "PEX-PERMISSION-TEST", "技术维护越权处置"
                ));
        assertEquals(ErrorCode.FORBIDDEN, resolveDenied.errorCode());

        var overview = paymentReconciliationService.overview(technicalUserId);
        assertEquals(1, overview.paymentPlanTotal());
        assertEquals(1, overview.paymentPaidCount());
        assertAmount("16.00", overview.paidWechatAmount());
        assertTrue(overview.formalReconciliationEnabled());
        assertEquals("GAP-006", overview.nextTask());
        assertEquals(1, overview.exceptionOpenCount());

        var summary = paymentRecoveryService.verifyExpiredPayments(
                adminId, 100, "资金操作人员核实超时支付"
        );
        assertEquals(0, summary.checked());
        paymentRecoveryService.resolveException(
                adminId, "PEX-PERMISSION-TEST", "资金操作人员核对完成"
        );
        assertEquals(1, count(
                """
                SELECT COUNT(*) FROM audit_event
                WHERE operator_user_id = ? AND action_code = 'VERIFY_EXPIRED_PAYMENTS'
                  AND reason = '资金操作人员核实超时支付'
                """,
                adminId
        ));
        assertEquals(1, count(
                """
                SELECT COUNT(*) FROM audit_event
                WHERE operator_user_id = ? AND action_code = 'RESOLVE_PAYMENT_EXCEPTION'
                  AND object_id = 'PEX-PERMISSION-TEST'
                  AND reason = '资金操作人员核对完成'
                """,
                adminId
        ));
    }

    @Test
    void teacherWalletMaintainsAppendOnlyLedgerAndIdempotency() {
        long teacherId = insertTeacherProfile(buyerId, "T-WALLET-LIFECYCLE", "ACTIVE");

        var issued = teacherWalletService.issue(
                teacherId, walletCommand("100.00", "ISSUE_BATCH", "ISSUE-001", "教师发币")
        );
        assertFalse(issued.replayed());
        assertAmount("100.00", issued.account().availableBalance());
        assertEquals(1, count("SELECT COUNT(*) FROM teacher_wallet_ledger"));

        var frozen = teacherWalletService.freeze(
                teacherId, walletCommand("30.00", "ORDER_PAYMENT", "PAY-001", "订单支付冻结")
        );
        assertAmount("70.00", frozen.account().availableBalance());
        assertAmount("30.00", frozen.account().frozenBalance());
        var freezeReplay = teacherWalletService.freeze(
                teacherId, walletCommand("30.00", "ORDER_PAYMENT", "PAY-001", "订单支付冻结")
        );
        assertTrue(freezeReplay.replayed());
        assertEquals(2, count("SELECT COUNT(*) FROM teacher_wallet_ledger"));
        BusinessException changedAmount = assertThrows(BusinessException.class,
                () -> teacherWalletService.freeze(
                        teacherId,
                        walletCommand("31.00", "ORDER_PAYMENT", "PAY-001", "错误金额重放")
                ));
        assertEquals(ErrorCode.CONFLICT, changedAmount.errorCode());

        var confirmed = teacherWalletService.confirm(
                teacherId, walletCommand("30.00", "ORDER_PAYMENT", "PAY-001", "支付确认消费")
        );
        assertAmount("70.00", confirmed.account().availableBalance());
        assertAmount("0.00", confirmed.account().frozenBalance());
        BusinessException wrongRelease = assertThrows(BusinessException.class,
                () -> teacherWalletService.release(
                        teacherId,
                        walletCommand("30.00", "ORDER_PAYMENT", "PAY-001", "重复释放")
                ));
        assertEquals(ErrorCode.CONFLICT, wrongRelease.errorCode());

        teacherWalletService.freeze(
                teacherId, walletCommand("20.00", "ORDER_PAYMENT", "PAY-002", "第二笔支付冻结")
        );
        var released = teacherWalletService.release(
                teacherId, walletCommand("20.00", "ORDER_PAYMENT", "PAY-002", "订单取消释放")
        );
        assertAmount("70.00", released.account().availableBalance());
        assertAmount("0.00", released.account().frozenBalance());

        var consumed = teacherWalletService.consume(
                teacherId, walletCommand("10.00", "DIRECT_CONSUME", "CONSUME-001", "直接消费")
        );
        assertAmount("60.00", consumed.account().availableBalance());
        var refunded = teacherWalletService.refund(
                teacherId, walletCommand("5.00", "AFTERSALE_REFUND", "REFUND-001", "虚拟币退回")
        );
        assertAmount("65.00", refunded.account().availableBalance());

        var myWallet = teacherWalletQueryService.myWallet(buyerId);
        assertAmount("65.00", myWallet.availableBalance());
        assertAmount("0.00", myWallet.frozenBalance());
        assertAmount("65.00", myWallet.totalBalance());
        assertEquals(7, teacherWalletQueryService.myLedger(buyerId, 50).size());
        assertEquals(7, teacherWalletQueryService.ledgerForAdmin(
                adminId, teacherId, 50
        ).size());

        var reconciliation = teacherWalletQueryService.reconcile(adminId, teacherId);
        assertTrue(reconciliation.balanced());
        assertAmount("65.00", reconciliation.accountAvailableBalance());
        assertAmount("65.00", reconciliation.ledgerAvailableBalance());
        assertEquals(7, reconciliation.ledgerEntryCount());

        BusinessException foreignUser = assertThrows(BusinessException.class,
                () -> teacherWalletQueryService.myWallet(otherUserId));
        assertEquals(ErrorCode.NOT_FOUND, foreignUser.errorCode());
        BusinessException adminDenied = assertThrows(BusinessException.class,
                () -> teacherWalletQueryService.walletForAdmin(buyerId, teacherId));
        assertEquals(ErrorCode.FORBIDDEN, adminDenied.errorCode());
    }

    @Test
    void teacherWalletConcurrentConsumeDoesNotOverdraw() throws Exception {
        long teacherId = insertTeacherProfile(buyerId, "T-WALLET-CONCURRENT", "ACTIVE");
        teacherWalletService.issue(
                teacherId,
                walletCommand("10.00", "ISSUE_BATCH", "ISSUE-CONCURRENT", "并发测试发币")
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
                                walletCommand(
                                        "1.00",
                                        "CONCURRENT_CONSUME",
                                        "CONSUME-" + sequence,
                                        "并发消费"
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
        assertAmount("0.00", teacherWalletQueryService.myWallet(buyerId).availableBalance());
        assertEquals(11, count("SELECT COUNT(*) FROM teacher_wallet_ledger"));
        assertTrue(teacherWalletQueryService.reconcile(adminId, teacherId).balanced());
    }

    @Test
    void teacherWalletIssueBatchIsIdempotentAndRecordsRowFailures() {
        long teacherOne = insertTeacherProfile(buyerId, "T-BATCH-ONE", "ACTIVE");
        long teacherTwo = insertTeacherProfile(otherUserId, "T-BATCH-TWO", "ACTIVE");
        var request = new TeacherWalletBatchService.BatchRequest(
                1L,
                "批量发放验收",
                List.of(
                        new TeacherWalletBatchService.IssueRowRequest(
                                teacherOne, new BigDecimal("12.34")
                        ),
                        new TeacherWalletBatchService.IssueRowRequest(
                                teacherTwo, new BigDecimal("5.00")
                        )
                )
        );
        var preview = teacherWalletBatchService.preview(
                adminId, "batch-idempotency-1", request
        );
        assertEquals("PREVIEWED", preview.batch().getStatus());
        assertEquals(2, preview.batch().getValidRows());
        assertEquals(0, preview.batch().getInvalidRows());
        assertEquals(2, preview.items().size());
        var replay = teacherWalletBatchService.preview(
                adminId, "batch-idempotency-1", request
        );
        assertEquals(preview.batch().getBatchNo(), replay.batch().getBatchNo());
        assertEquals(1, count("SELECT COUNT(*) FROM teacher_wallet_issue_batch"));
        assertEquals(0, count("SELECT COUNT(*) FROM teacher_wallet_account"));

        jdbcTemplate.update(
                "UPDATE identity_teacher_profile SET status = 'CLOSED' WHERE id = ?",
                teacherTwo
        );
        var confirmed = teacherWalletBatchService.confirm(
                adminId, preview.batch().getBatchNo()
        );
        assertEquals("COMPLETED_WITH_ERRORS", confirmed.batch().getStatus());
        assertEquals(1, confirmed.batch().getSuccessRows());
        assertEquals(1, confirmed.batch().getFailedRows());
        assertEquals("SUCCESS", confirmed.items().stream()
                .filter(item -> item.rowNo() == 1)
                .findFirst().orElseThrow().resultStatus());
        assertEquals("FAILED", confirmed.items().stream()
                .filter(item -> item.rowNo() == 2)
                .findFirst().orElseThrow().resultStatus());
        assertAmount("12.34", teacherWalletQueryService.myWallet(buyerId).availableBalance());

        var replayConfirm = teacherWalletBatchService.confirm(
                adminId, preview.batch().getBatchNo()
        );
        assertEquals(confirmed.batch().getSuccessRows(), replayConfirm.batch().getSuccessRows());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM teacher_wallet_ledger WHERE teacher_id = ? "
                        + "AND business_type = 'ISSUE_BATCH'",
                teacherOne
        ));
        var openExceptions = teacherWalletExceptionService.list(
                adminId, 1L, "OPEN", 50
        );
        assertEquals(1, openExceptions.size());
        assertEquals("ISSUE_FAILED", openExceptions.get(0).exceptionCode());
        var resolved = teacherWalletExceptionService.resolve(
                adminId, openExceptions.get(0).exceptionNo(), "已核对教师关闭原因"
        );
        assertEquals("RESOLVED", resolved.status());
    }

    @Test
    void teacherWalletMigrationAndCorrectionArePairedAndReviewed() {
        long sourceTeacher = insertTeacherProfile(buyerId, "T-MIGRATE-SOURCE", "ACTIVE");
        long targetTeacher = insertTeacherProfile(otherUserId, "T-MIGRATE-TARGET", "ACTIVE");
        teacherWalletService.issue(
                sourceTeacher, walletCommand("100.00", "ISSUE_BATCH", "MIGRATE-ISSUE", "迁移前发币")
        );

        var migration = teacherWalletMigrationService.migrate(
                adminId,
                new TeacherWalletMigrationService.MigrationRequest(
                        sourceTeacher,
                        targetTeacher,
                        new BigDecimal("30.00"),
                        "MIGRATION-001",
                        "教师账号迁移"
                )
        );
        assertFalse(migration.replayed());
        assertEquals("COMPLETED", migration.transfer().status());
        assertAmount("70.00", teacherWalletQueryService.myWallet(buyerId).availableBalance());
        assertAmount("30.00", teacherWalletQueryService.myWallet(otherUserId).availableBalance());
        assertEquals(1, count("SELECT COUNT(*) FROM teacher_wallet_transfer"));
        assertEquals(2, count(
                """
                SELECT COUNT(*) FROM teacher_wallet_ledger
                WHERE business_type = 'ACCOUNT_MIGRATION'
                  AND business_no = 'MIGRATION-001'
                """
        ));
        var migrationReplay = teacherWalletMigrationService.migrate(
                adminId,
                new TeacherWalletMigrationService.MigrationRequest(
                        sourceTeacher,
                        targetTeacher,
                        new BigDecimal("30.00"),
                        "MIGRATION-001",
                        "教师账号迁移"
                )
        );
        assertTrue(migrationReplay.replayed());
        assertEquals(3, count("SELECT COUNT(*) FROM teacher_wallet_ledger"));
        BusinessException migrationChanged = assertThrows(BusinessException.class,
                () -> teacherWalletMigrationService.migrate(
                        adminId,
                        new TeacherWalletMigrationService.MigrationRequest(
                                sourceTeacher,
                                targetTeacher,
                                new BigDecimal("31.00"),
                                "MIGRATION-001",
                                "金额变化"
                        )
                ));
        assertEquals(ErrorCode.CONFLICT, migrationChanged.errorCode());
        BusinessException migrationDenied = assertThrows(BusinessException.class,
                () -> teacherWalletMigrationService.migrate(
                        buyerId,
                        new TeacherWalletMigrationService.MigrationRequest(
                                sourceTeacher,
                                targetTeacher,
                                new BigDecimal("1.00"),
                                "MIGRATION-DENIED",
                                "越权迁移"
                        )
                ));
        assertEquals(ErrorCode.FORBIDDEN, migrationDenied.errorCode());

        var correction = teacherWalletCorrectionService.request(
                adminId,
                "correction-idempotency-1",
                new TeacherWalletCorrectionService.CorrectionRequest(
                        sourceTeacher,
                        "DEBIT",
                        new BigDecimal("10.00"),
                        "人工扣减纠正"
                )
        );
        assertEquals("PENDING_REVIEW", correction.status());
        var correctionReplay = teacherWalletCorrectionService.request(
                adminId,
                "correction-idempotency-1",
                new TeacherWalletCorrectionService.CorrectionRequest(
                        sourceTeacher,
                        "DEBIT",
                        new BigDecimal("10.00"),
                        "人工扣减纠正"
                )
        );
        assertEquals(correction.correctionNo(), correctionReplay.correctionNo());
        BusinessException selfReview = assertThrows(BusinessException.class,
                () -> teacherWalletCorrectionService.review(
                        adminId,
                        correction.correctionNo(),
                        new TeacherWalletCorrectionService.ReviewRequest(
                                "APPROVE", "本人审批"
                        )
                ));
        assertEquals(ErrorCode.CONFLICT, selfReview.errorCode());

        long reviewerId = insertUser("USR-WALLET-REVIEWER");
        grantPlatformPermissions(
                reviewerId,
                "WALLET_REVIEWER_ROLE",
                "teacher:wallet:read",
                "teacher:wallet:correct:approve"
        );
        var approved = teacherWalletCorrectionService.review(
                reviewerId,
                correction.correctionNo(),
                new TeacherWalletCorrectionService.ReviewRequest(
                        "APPROVE", "复核无误"
                )
        );
        assertFalse(approved.replayed());
        assertEquals("APPROVED", approved.correction().status());
        assertNotNull(approved.correction().ledgerNo());
        assertAmount("60.00", teacherWalletQueryService.myWallet(buyerId).availableBalance());

        var rejectedCorrection = teacherWalletCorrectionService.request(
                adminId,
                "correction-idempotency-2",
                new TeacherWalletCorrectionService.CorrectionRequest(
                        sourceTeacher,
                        "CREDIT",
                        new BigDecimal("5.00"),
                        "人工增补纠正"
                )
        );
        var rejected = teacherWalletCorrectionService.review(
                reviewerId,
                rejectedCorrection.correctionNo(),
                new TeacherWalletCorrectionService.ReviewRequest(
                        "REJECT", "依据不足"
                )
        );
        assertEquals("REJECTED", rejected.correction().status());
        assertNull(rejected.correction().ledgerNo());
        assertAmount("60.00", teacherWalletQueryService.myWallet(buyerId).availableBalance());

        var correctionReport = teacherWalletReportService.ledger(
                adminId,
                new TeacherWalletReportService.ReportQuery(
                        1L,
                        sourceTeacher,
                        null,
                        "CORRECTION_DEBIT",
                        null,
                        null,
                        100
                )
        );
        assertEquals(1, correctionReport.size());
        assertEquals("MANUAL_CORRECTION", correctionReport.get(0).getBusinessType());
        assertTrue(teacherWalletQueryService.reconcile(adminId, sourceTeacher).balanced());
        assertTrue(teacherWalletQueryService.reconcile(adminId, targetTeacher).balanced());
    }

    @Test
    void productDictionaryManagesCategoriesTagsAndSensitiveWords() {
        ProductCategoryRecord category = productDictionaryService.createCategory(
                adminId, "FRUIT", "水果", 2, null
        );
        assertEquals("ACTIVE", category.getStatus());
        BusinessException duplicateCategory = assertThrows(BusinessException.class,
                () -> productDictionaryService.createCategory(adminId, "FRUIT", "重复分类", 3, null));
        assertEquals(ErrorCode.CONFLICT, duplicateCategory.errorCode());

        long villageManager = insertUser("USR-DICT-VILLAGE");
        grantVillage(villageManager, villageOne, "product:manage");
        BusinessException dictionaryDenied = assertThrows(BusinessException.class,
                () -> productDictionaryService.createTag(villageManager, "TAG-DENIED", "越权标签", 1));
        assertEquals(ErrorCode.FORBIDDEN, dictionaryDenied.errorCode());
        assertTrue(productDictionaryService.listTags().isEmpty());

        ProductTagRecord tag = productDictionaryService.createTag(adminId, "FRESH", "新鲜", 1);
        ProductTagRecord disabled = productDictionaryService.updateTag(
                adminId, tag.getId(), "新鲜", 1, "DISABLED"
        );
        assertEquals("DISABLED", disabled.getStatus());
        ProductRecord invalidProduct = buildProduct(villageOne, "停用标签商品", "12.00");
        invalidProduct.setCategoryId(category.getId());
        invalidProduct.setTagIds(List.of(tag.getId()));
        BusinessException disabledTag = assertThrows(BusinessException.class,
                () -> productService.create(adminId, invalidProduct));
        assertEquals(ErrorCode.BAD_REQUEST, disabledTag.errorCode());

        productDictionaryService.updateTag(adminId, tag.getId(), "新鲜", 1, "ACTIVE");
        ProductRecord taggedProduct = buildProduct(villageOne, "带标签水果", "12.00");
        taggedProduct.setCategoryId(category.getId());
        taggedProduct.setTagIds(List.of(tag.getId()));
        ProductRecord created = productService.create(adminId, taggedProduct);
        attachProductMedia(adminId, villageOne, created.getId(), created.getProductNo());
        productPublicationService.publish(adminId, created.getId());
        ProductRecord onSale = productService.listOnSale(villageOne).stream()
                .filter(product -> product.getId().equals(created.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(List.of(tag.getId()), onSale.getTagIds());

        SensitiveWordRuleRecord rule = sensitiveWordService.createRule(
                adminId, "测试敏感", "SUSPICIOUS"
        );
        assertEquals(1, rule.getVersion());
        assertEquals(1, sensitiveWordService.listHistory(adminId, rule.getId()).size());
        BusinessException wordDenied = assertThrows(BusinessException.class,
                () -> sensitiveWordService.createRule(villageManager, "越权词", "BLOCKED"));
        assertEquals(ErrorCode.FORBIDDEN, wordDenied.errorCode());
        SensitiveWordRuleRecord updatedRule = sensitiveWordService.updateRule(
                adminId, rule.getId(), "测试违规", "BLOCKED", "ACTIVE"
        );
        assertEquals(2, updatedRule.getVersion());
        assertEquals(2, sensitiveWordService.listHistory(adminId, rule.getId()).size());
        assertEquals("BLOCKED", sensitiveWordService.evaluate("这是测试违规内容"));
        assertEquals("CLEAN", sensitiveWordService.evaluate("正常商品内容"));
        assertEquals("BLOCKED", sensitiveWordService.evaluate("包含违禁内容"));
        BusinessException duplicateWord = assertThrows(BusinessException.class,
                () -> sensitiveWordService.createRule(adminId, "测试违规", "SUSPICIOUS"));
        assertEquals(ErrorCode.CONFLICT, duplicateWord.errorCode());
    }
    @Test
    void productMediaAndQualificationReviewWork() {
        long villageManager = insertUser("USR-PRODUCT-ASSET");
        grantVillage(villageManager, villageOne, "product:manage");
        ProductRecord product = productService.create(
                villageManager, buildProduct(villageOne, "媒体资质商品", "12.00")
        );
        BusinessException noMedia = assertThrows(BusinessException.class,
                () -> productPublicationService.publish(villageManager, product.getId()));
        assertEquals(ErrorCode.BAD_REQUEST, noMedia.errorCode());
        assertEquals("商品至少需要一张图片才能发布", noMedia.getMessage());

        String imageFile = insertFileMetadata(villageManager, villageOne, "ASSET-IMG-" + product.getId(), "image/png");
        productService.replaceMedia(villageManager, product.getId(), List.of(imageFile));
        assertEquals(1, productService.listMedia(product.getId()).size());
        productPublicationService.publish(villageManager, product.getId());
        ProductRecord onSale = productService.listOnSale(villageOne).stream()
                .filter(item -> item.getId().equals(product.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(List.of(imageFile), onSale.getMediaFileNos());

        String adminFile = insertFileMetadata(adminId, villageOne, "ASSET-ADMIN-" + product.getId(), "image/png");
        BusinessException mediaOwnership = assertThrows(BusinessException.class,
                () -> productService.replaceMedia(villageManager, product.getId(), List.of(adminFile)));
        assertEquals(ErrorCode.FORBIDDEN, mediaOwnership.errorCode());

        String pdfFile = insertFileMetadata(villageManager, villageOne, "ASSET-PDF-" + product.getId(), "application/pdf");
        var qualification = productService.submitQualification(
                villageManager, product.getId(), "质量检测报告", pdfFile
        );
        assertEquals("PENDING", qualification.getStatus());
        assertEquals(0, productService.listApprovedQualifications(product.getId()).size());
        assertEquals(1, productService.listQualificationsForAdmin(villageManager, product.getId()).size());

        BusinessException reviewDenied = assertThrows(BusinessException.class,
                () -> productService.reviewQualification(
                        villageManager, qualification.getId(), "APPROVE", null
                ));
        assertEquals(ErrorCode.FORBIDDEN, reviewDenied.errorCode());
        BusinessException rejectWithoutReason = assertThrows(BusinessException.class,
                () -> productService.reviewQualification(adminId, qualification.getId(), "REJECT", null));
        assertEquals(ErrorCode.BAD_REQUEST, rejectWithoutReason.errorCode());
        var rejected = productService.reviewQualification(
                adminId, qualification.getId(), "REJECT", "资质不清晰"
        );
        assertEquals("REJECTED", rejected.getStatus());
        assertEquals(0, productService.listApprovedQualifications(product.getId()).size());

        String imageQualificationFile = insertFileMetadata(
                villageManager, villageOne, "ASSET-QUAL-IMG-" + product.getId(), "image/png"
        );
        var second = productService.submitQualification(
                villageManager, product.getId(), "生产许可证", imageQualificationFile
        );
        var approved = productService.reviewQualification(
                adminId, second.getId(), "APPROVE", null
        );
        assertEquals("APPROVED", approved.getStatus());
        assertEquals(1, productService.listApprovedQualifications(product.getId()).size());
        assertEquals(2, productService.listQualificationsForAdmin(adminId, product.getId()).size());

        String textFile = insertFileMetadata(
                villageManager, villageOne, "ASSET-TEXT-" + product.getId(), "text/plain"
        );
        BusinessException badType = assertThrows(BusinessException.class,
                () -> productService.submitQualification(
                        villageManager, product.getId(), "错误类型资质", textFile
                ));
        assertEquals(ErrorCode.BAD_REQUEST, badType.errorCode());
    }
    private void confirmReceipt(OrderRecord order) {
        logisticsService.createPackage(adminId, order.getOrderNo(), "SF", "SF-" + order.getOrderNo());
        orderService.confirmReceipt(buyerId, order.getOrderNo());
    }
    private void expirePlan(String paymentPlanNo) {
        jdbcTemplate.update(
                "UPDATE payment_plan SET created_at = ? WHERE payment_plan_no = ?",
                LocalDateTime.now().minusMinutes(20), paymentPlanNo
        );
    }
    @Test
    void reviewLifecycleFollowsPrdRules() {
        OrderRecord orderOne = createPaidOrder(1, "order-review-1", "pay-review-1");
        Long itemOne = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, orderOne.getId()
        );
        BusinessException beforeReceipt = assertThrows(BusinessException.class,
                () -> reviewService.create(buyerId, orderOne.getOrderNo(), itemOne, 5, "很好", List.of()));
        assertEquals(ErrorCode.CONFLICT, beforeReceipt.errorCode());

        confirmReceipt(orderOne);
        OrderRecord deliveredOrder = orderService.get(orderOne.getOrderNo());
        assertEquals("DELIVERED", deliveredOrder.getDeliveryStatus());
        assertEquals("COMPLETED", deliveredOrder.getOrderStatus());

        jdbcTemplate.update("""
                INSERT INTO file_metadata(
                    file_no, object_key, original_name, mime_type, size_bytes, sha256,
                    owner_user_id, village_id, business_type, sensitivity, scan_status, status
                ) VALUES ('FIL-REVIEW-1', 'p2/review/f1.png', 'f1.png', 'image/png', 128, ?, ?, ?, 'REVIEW', 'INTERNAL', 'CLEAN', 'ACTIVE')
                """, "a".repeat(64), buyerId, villageOne);
        ProductReviewRecord review = reviewService.create(
                buyerId, orderOne.getOrderNo(), itemOne, 5, "新鲜好吃", List.of("FIL-REVIEW-1")
        );
        assertEquals("PUBLISHED", review.getStatus());
        assertNotNull(review.getPublishedAt());
        assertEquals(1, review.getImageFileNos().size());
        assertEquals(1, reviewService.listPublishedByProduct(productA, 50).size());
        assertEquals(1, reviewService.listMine(buyerId, 50).size());

        BusinessException duplicate = assertThrows(BusinessException.class,
                () -> reviewService.create(buyerId, orderOne.getOrderNo(), itemOne, 5, "再次评价", List.of()));
        assertEquals(ErrorCode.CONFLICT, duplicate.errorCode());

        ProductReviewRecord modified = reviewService.modify(buyerId, review.getId(), 4, "还不错", List.of());
        assertEquals("还不错", modified.getContent());
        assertEquals(4, modified.getRating());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM product_review_audit WHERE review_id = ? AND action_code = 'MODIFY'",
                review.getId()
        ));

        sensitiveWordService.createRule(adminId, "差评", "SUSPICIOUS");
        BusinessException modifyBlocked = assertThrows(BusinessException.class,
                () -> reviewService.modify(buyerId, review.getId(), 1, "差评内容", List.of()));
        assertEquals(ErrorCode.CONFLICT, modifyBlocked.errorCode());
        assertEquals("还不错", scalarString(
                "SELECT content FROM product_review WHERE id = ?", review.getId()
        ));

        reviewService.delete(buyerId, review.getId());
        assertEquals("DELETED", scalarString("SELECT status FROM product_review WHERE id = ?", review.getId()));
        assertEquals(0, reviewService.listPublishedByProduct(productA, 50).size());
        assertEquals(0, reviewService.listMine(buyerId, 50).size());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM product_review_audit WHERE review_id = ? AND action_code = 'DELETE'",
                review.getId()
        ));

        ProductReviewRecord republished = reviewService.create(
                buyerId, orderOne.getOrderNo(), itemOne, 5, "重新评价", List.of()
        );
        assertEquals("PUBLISHED", republished.getStatus());
        assertEquals(1, reviewService.listPublishedByProduct(productA, 50).size());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM product_review_audit WHERE review_id = ? AND action_code = 'DELETE'",
                review.getId()
        ));


        OrderRecord orderTwo = createPaidOrder(1, "order-review-2", "pay-review-2");
        confirmReceipt(orderTwo);
        Long itemTwo = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, orderTwo.getId()
        );
        BusinessException blocked = assertThrows(BusinessException.class,
                () -> reviewService.create(buyerId, orderTwo.getOrderNo(), itemTwo, 1, "包含违禁内容", List.of()));
        assertEquals(ErrorCode.BAD_REQUEST, blocked.errorCode());
        assertEquals(0, count("SELECT COUNT(*) FROM product_review WHERE order_item_id = ?", itemTwo));

        ProductReviewRecord pending = reviewService.create(
                buyerId, orderTwo.getOrderNo(), itemTwo, 2, "差评内容", List.of()
        );
        assertEquals("PENDING_REVIEW", pending.getStatus());
        assertEquals(1, reviewService.listPublishedByProduct(productA, 50).size());
        long villageReviewManager = insertUser("USR-REVIEW-VILLAGE");
        grantVillage(villageReviewManager, villageOne, "review:manage");
        assertEquals(1, reviewService.listForAdmin(villageReviewManager, villageOne, "PENDING_REVIEW", 50).size());
        BusinessException listNoScope = assertThrows(BusinessException.class,
                () -> reviewService.listForAdmin(villageReviewManager, villageTwo, null, 50));
        assertEquals(ErrorCode.FORBIDDEN, listNoScope.errorCode());
        BusinessException buyerModerate = assertThrows(BusinessException.class,
                () -> reviewService.moderate(buyerId, pending.getId(), "APPROVE", "越权审核"));
        assertEquals(ErrorCode.FORBIDDEN, buyerModerate.errorCode());
        BusinessException rejectWithoutReason = assertThrows(BusinessException.class,
                () -> reviewService.moderate(villageReviewManager, pending.getId(), "REJECT", null));
        assertEquals(ErrorCode.BAD_REQUEST, rejectWithoutReason.errorCode());
        ProductReviewRecord rejected = reviewService.moderate(
                villageReviewManager, pending.getId(), "REJECT", "内容不实"
        );
        assertEquals("REJECTED", rejected.getStatus());
        assertEquals(1, reviewService.listPublishedByProduct(productA, 50).size());

        OrderRecord orderThree = createPaidOrder(1, "order-review-3", "pay-review-3");
        confirmReceipt(orderThree);
        Long itemThree = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?", Long.class, orderThree.getId()
        );
        ProductReviewRecord secondPending = reviewService.create(
                buyerId, orderThree.getOrderNo(), itemThree, 3, "差评第二次", List.of()
        );
        assertEquals("PENDING_REVIEW", secondPending.getStatus());
        ProductReviewRecord approved = reviewService.moderate(
                villageReviewManager, secondPending.getId(), "APPROVE", "核实正常"
        );
        assertEquals("PUBLISHED", approved.getStatus());
        assertNotNull(approved.getPublishedAt());
        assertEquals(2, reviewService.listPublishedByProduct(productA, 50).size());

        BusinessException tooManyImages = assertThrows(BusinessException.class,
                () -> reviewService.create(
                        buyerId, orderThree.getOrderNo(), itemThree, 5, "合法内容",
                        List.of("1", "2", "3", "4", "5")
                ));
        assertEquals(ErrorCode.BAD_REQUEST, tooManyImages.errorCode());
        BusinessException unknownImage = assertThrows(BusinessException.class,
                () -> reviewService.create(
                        buyerId, orderThree.getOrderNo(), itemThree, 5, "合法内容", List.of("FIL-NOT-EXIST")
                ));
        assertEquals(ErrorCode.NOT_FOUND, unknownImage.errorCode());
    }

    @Test
    void scheduledProductPublicationAndOffShelfRemainCompliantAndAudited() {
        long villageManager = insertUser("USR-PRODUCT-SCHEDULE");
        grantVillage(villageManager, villageOne, "product:manage");

        ProductRecord valid = productService.create(
                villageManager, buildProduct(villageOne, "定时上架商品", "15.00")
        );
        attachProductMedia(villageManager, villageOne, valid.getId(), valid.getProductNo());
        Instant scheduledOn = Instant.now().plusSeconds(3600);
        Instant scheduledOff = scheduledOn.plusSeconds(3600);
        ProductRecord scheduled = productScheduleService.configure(
                villageManager, valid.getId(), scheduledOn, scheduledOff
        );
        assertEquals("SCHEDULED", scheduled.getStatus());
        assertNotNull(scheduled.getScheduledOnAt());
        assertNotNull(scheduled.getScheduledOffAt());

        int published = productScheduleService.processDue(
                LocalDateTime.ofInstant(scheduledOn, ZoneOffset.UTC)
        );
        assertTrue(published >= 1);
        assertEquals("ON_SALE", scalarString(
                "SELECT status FROM product WHERE id = ?", valid.getId()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event WHERE object_type = 'PRODUCT' "
                        + "AND object_id = ? AND action_code = 'PRODUCT_SCHEDULE_ON'",
                String.valueOf(valid.getId())
        ));

        int offShelfed = productScheduleService.processDue(
                LocalDateTime.ofInstant(scheduledOff, ZoneOffset.UTC)
        );
        assertTrue(offShelfed >= 1);
        assertEquals("SUSPENDED", scalarString(
                "SELECT status FROM product WHERE id = ?", valid.getId()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event WHERE object_type = 'PRODUCT' "
                        + "AND object_id = ? AND action_code = 'PRODUCT_SCHEDULE_OFF'",
                String.valueOf(valid.getId())
        ));

        sensitiveWordService.createRule(adminId, "待核实", "SUSPICIOUS");
        ProductRecord suspicious = productService.create(
                villageManager, buildProduct(villageOne, "待核实商品", "16.00")
        );
        attachProductMedia(villageManager, villageOne, suspicious.getId(), suspicious.getProductNo());
        Instant suspiciousOn = Instant.now().plusSeconds(7200);
        productScheduleService.configure(villageManager, suspicious.getId(), suspiciousOn, null);
        productScheduleService.processDue(LocalDateTime.ofInstant(suspiciousOn, ZoneOffset.UTC));
        assertEquals("PENDING_REVIEW", scalarString(
                "SELECT status FROM product WHERE id = ?", suspicious.getId()
        ));
        assertTrue(productService.listOnSale(villageOne).stream()
                .noneMatch(product -> product.getId().equals(suspicious.getId())));

        ProductRecord invalid = productService.create(
                villageManager, buildProduct(villageOne, "无图定时商品", "17.00")
        );
        Instant invalidOn = Instant.now().plusSeconds(10800);
        productScheduleService.configure(villageManager, invalid.getId(), invalidOn, null);
        productScheduleService.processDue(LocalDateTime.ofInstant(invalidOn, ZoneOffset.UTC));
        assertEquals("SCHEDULED", scalarString(
                "SELECT status FROM product WHERE id = ?", invalid.getId()
        ));
        assertTrue(productService.listOnSale(villageOne).stream()
                .noneMatch(product -> product.getId().equals(invalid.getId())));

        BusinessException pastTime = assertThrows(BusinessException.class,
                () -> productScheduleService.configure(
                        villageManager, valid.getId(), Instant.now().minusSeconds(1), null
                ));
        assertEquals(ErrorCode.BAD_REQUEST, pastTime.errorCode());
    }

    @Test
    void suspiciousProductNeedsPlatformReviewAndSupportsPostSupervision() {
        sensitiveWordService.createRule(adminId, "待确认", "SUSPICIOUS");
        ProductRecord rejectDraft = productService.create(
                adminId, buildProduct(villageOne, "待确认商品甲", "18.00")
        );
        attachProductMedia(adminId, villageOne, rejectDraft.getId(), rejectDraft.getProductNo());
        productPublicationService.publish(adminId, rejectDraft.getId());
        assertEquals("PENDING_REVIEW", scalarString(
                "SELECT status FROM product WHERE id = ?", rejectDraft.getId()
        ));

        ProductRecord approveDraft = productService.create(
                adminId, buildProduct(villageOne, "待确认商品乙", "19.00")
        );
        attachProductMedia(adminId, villageOne, approveDraft.getId(), approveDraft.getProductNo());
        productPublicationService.publish(adminId, approveDraft.getId());
        assertEquals("PENDING_REVIEW", scalarString(
                "SELECT status FROM product WHERE id = ?", approveDraft.getId()
        ));

        long villageManager = insertUser("USR-PRODUCT-MODERATION-DENIED");
        grantVillage(villageManager, villageOne, "product:manage");
        BusinessException villageModeration = assertThrows(BusinessException.class,
                () -> productPublicationService.moderate(
                        villageManager, rejectDraft.getId(), "REJECT", "越权审核"
                ));
        assertEquals(ErrorCode.FORBIDDEN, villageModeration.errorCode());

        List<ProductRecord> pending = productAdministrationService.listForAdmin(
                adminId, null, "PENDING_REVIEW", 100
        );
        assertTrue(pending.stream().anyMatch(product -> product.getId().equals(rejectDraft.getId())));
        assertTrue(pending.stream().anyMatch(product -> product.getId().equals(approveDraft.getId())));

        BusinessException rejectWithoutReason = assertThrows(BusinessException.class,
                () -> productPublicationService.moderate(
                        adminId, rejectDraft.getId(), "REJECT", null
                ));
        assertEquals(ErrorCode.BAD_REQUEST, rejectWithoutReason.errorCode());
        ProductRecord rejected = productPublicationService.moderate(
                adminId, rejectDraft.getId(), "REJECT", "商品描述不清晰"
        );
        assertEquals("REJECTED", rejected.getStatus());
        assertEquals("商品描述不清晰", rejected.getModerationReason());

        ProductRecord approved = productPublicationService.moderate(
                adminId, approveDraft.getId(), "APPROVE", "人工核实内容正常"
        );
        assertEquals("ON_SALE", approved.getStatus());
        assertTrue(productService.listOnSale(villageOne).stream()
                .anyMatch(product -> product.getId().equals(approveDraft.getId())));

        BusinessException suspendWithoutReason = assertThrows(BusinessException.class,
                () -> productPublicationService.moderate(
                        adminId, approveDraft.getId(), "SUSPEND", null
                ));
        assertEquals(ErrorCode.BAD_REQUEST, suspendWithoutReason.errorCode());
        ProductRecord suspended = productPublicationService.moderate(
                adminId, approveDraft.getId(), "SUSPEND", "平台事后监管发现违规"
        );
        assertEquals("SUSPENDED", suspended.getStatus());
        assertTrue(productService.listOnSale(villageOne).stream()
                .noneMatch(product -> product.getId().equals(approveDraft.getId())));
        BusinessException republishSuspended = assertThrows(BusinessException.class,
                () -> productPublicationService.publish(adminId, approveDraft.getId()));
        assertEquals(ErrorCode.CONFLICT, republishSuspended.errorCode());
        BusinessException scheduleSuspended = assertThrows(BusinessException.class,
                () -> productScheduleService.configure(
                        adminId, approveDraft.getId(), Instant.now().plusSeconds(3600), null
                ));
        assertEquals(ErrorCode.CONFLICT, scheduleSuspended.errorCode());

        ProductRecord blockedDraft = productService.create(
                adminId, buildProduct(villageOne, "违禁审核商品", "20.00")
        );
        attachProductMedia(adminId, villageOne, blockedDraft.getId(), blockedDraft.getProductNo());
        BusinessException blocked = assertThrows(BusinessException.class,
                () -> productPublicationService.publish(adminId, blockedDraft.getId()));
        assertEquals(ErrorCode.CONFLICT, blocked.errorCode());

        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event WHERE object_id = ? "
                        + "AND action_code = 'PRODUCT_PUBLISH_REVIEW'",
                String.valueOf(rejectDraft.getId())
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event WHERE object_id = ? "
                        + "AND action_code = 'PRODUCT_PUBLISH_REVIEW'",
                String.valueOf(approveDraft.getId())
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event WHERE action_code = 'PRODUCT_MODERATION_REJECT'"
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event WHERE action_code = 'PRODUCT_MODERATION_APPROVE'"
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event WHERE action_code = 'PRODUCT_MODERATION_SUSPEND'"
        ));
    }

    @Test
    void commissionRulesSnapshotAccrualAndAppendOnlyRefundAdjustments() {
        OrderRecord withoutRule = createOrder(2, "commission-order-no-rule");
        assertNull(orderService.get(withoutRule.getOrderNo()).getCommissionRuleVersionId());
        assertNull(orderService.get(withoutRule.getOrderNo()).getCommissionRate());
        payOrder(withoutRule, "commission-payment-no-rule");
        CommissionAccrualRecord unconfigured = commissionAdjustmentService.accrual(
                adminId, withoutRule.getOrderNo()
        );
        assertEquals("RATE_UNCONFIGURED", unconfigured.status());
        assertNull(unconfigured.ruleVersionId());
        assertNull(unconfigured.commissionRate());
        assertNull(unconfigured.accruedAmount());
        assertAmount("20.00", unconfigured.productWechatAmount());
        assertAmount("0.00", unconfigured.productVirtualAmount());
        assertAmount("20.00", unconfigured.commissionBase());
        assertEquals("UNROUNDED", unconfigured.roundingStatus());
        assertEquals("NOT_SETTLED", unconfigured.settlementStatus());

        BusinessException createDenied = assertThrows(BusinessException.class,
                () -> commissionRuleService.createRule(
                        buyerId,
                        new CommissionRuleService.RuleCreateRequest(
                                "COMMISSION_DENIED",
                                "越权佣金规则",
                                "PLATFORM",
                                null
                        )
                ));
        assertEquals(ErrorCode.FORBIDDEN, createDenied.errorCode());

        CommissionRuleRecord platformRule = commissionRuleService.createRule(
                adminId,
                new CommissionRuleService.RuleCreateRequest(
                        "PLATFORM_COMMISSION",
                        "平台佣金规则",
                        "PLATFORM",
                        null
                )
        );
        LocalDateTime effectiveFrom =
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1);
        CommissionRuleVersionRecord platformVersion =
                commissionRuleService.createVersion(
                        adminId,
                        platformRule.ruleCode(),
                        new CommissionRuleService.VersionCreateRequest(
                                new BigDecimal("0.05"),
                                effectiveFrom,
                                null,
                                "平台比例"
                        )
                );
        commissionRuleService.activateVersion(
                adminId, platformRule.ruleCode(), platformVersion.versionNo()
        );

        CommissionRuleRecord villageRule = commissionRuleService.createRule(
                adminId,
                new CommissionRuleService.RuleCreateRequest(
                        "VILLAGE_COMMISSION_ONE",
                        "东石村佣金规则",
                        "VILLAGE",
                        villageOne
                )
        );
        CommissionRuleVersionRecord villageVersion =
                commissionRuleService.createVersion(
                        adminId,
                        villageRule.ruleCode(),
                        new CommissionRuleService.VersionCreateRequest(
                                new BigDecimal("0.125"),
                                effectiveFrom,
                                null,
                                "东石村比例"
                        )
                );
        commissionRuleService.activateVersion(
                adminId, villageRule.ruleCode(), villageVersion.versionNo()
        );

        OrderRecord configured = createOrder(3, "commission-order-configured");
        OrderRecord configuredSnapshot = orderService.get(configured.getOrderNo());
        assertEquals(
                villageVersion.id(),
                configuredSnapshot.getCommissionRuleVersionId()
        );
        assertAmount("0.125", configuredSnapshot.getCommissionRate());
        payOrder(configured, "commission-payment-configured");

        CommissionAccrualRecord accrual = commissionAdjustmentService.accrual(
                adminId, configured.getOrderNo()
        );
        assertEquals("CALCULATED", accrual.status());
        assertEquals(villageVersion.id(), accrual.ruleVersionId());
        assertAmount("0.125", accrual.commissionRate());
        assertAmount("30.00", accrual.productWechatAmount());
        assertAmount("0.00", accrual.productVirtualAmount());
        assertAmount("30.00", accrual.commissionBase());
        assertAmount("3.75", accrual.accruedAmount());
        assertEquals("UNROUNDED", accrual.roundingStatus());
        assertEquals("NOT_SETTLED", accrual.settlementStatus());

        CommissionRuleVersionRecord newVersion =
                commissionRuleService.createVersion(
                        adminId,
                        villageRule.ruleCode(),
                        new CommissionRuleService.VersionCreateRequest(
                                new BigDecimal("0.20"),
                                effectiveFrom.plusSeconds(1),
                                null,
                                "调整后的比例"
                        )
                );
        commissionRuleService.activateVersion(
                adminId, villageRule.ruleCode(), newVersion.versionNo()
        );
        OrderRecord historicalOrder = orderService.get(configured.getOrderNo());
        assertEquals(
                villageVersion.id(),
                historicalOrder.getCommissionRuleVersionId()
        );
        assertAmount("0.125", historicalOrder.getCommissionRate());
        CommissionAccrualRecord historicalAccrual =
                commissionAdjustmentService.accrual(
                        adminId, configured.getOrderNo()
                );
        assertEquals(villageVersion.id(), historicalAccrual.ruleVersionId());
        assertAmount("0.125", historicalAccrual.commissionRate());
        assertAmount("3.75", historicalAccrual.accruedAmount());

        OrderRecord latestOrder = createOrder(1, "commission-order-latest");
        OrderRecord latestSnapshot = orderService.get(latestOrder.getOrderNo());
        assertEquals(
                newVersion.id(),
                latestSnapshot.getCommissionRuleVersionId()
        );
        assertAmount("0.20", latestSnapshot.getCommissionRate());

        paymentService.refund(
                configured.getOrderNo(),
                new BigDecimal("13.00"),
                "commission-refund-one"
        );
        paymentService.refund(
                configured.getOrderNo(),
                new BigDecimal("13.00"),
                "commission-refund-one"
        );
        List<CommissionAdjustmentRecord> adjustments =
                commissionAdjustmentService.adjustments(
                        adminId, configured.getOrderNo()
                );
        assertEquals(1, adjustments.size());
        CommissionAdjustmentRecord adjustment = adjustments.get(0);
        assertEquals("PENDING_CONFIRMATION", adjustment.status());
        assertAmount("13.00", adjustment.refundAmount());
        assertNull(adjustment.baseReduction());
        assertNull(adjustment.adjustmentAmount());
        assertAmount(
                "3.75",
                commissionAdjustmentService.accrual(
                        adminId, configured.getOrderNo()
                ).accruedAmount()
        );

        long villageReader = insertUser("USR-COMMISSION-READER");
        grantVillage(
                villageReader, villageOne, "finance:commission:read"
        );
        assertNotNull(
                commissionAdjustmentService.accrual(
                        villageReader, configured.getOrderNo()
                )
        );
        BusinessException adjustDenied = assertThrows(BusinessException.class,
                () -> commissionAdjustmentService.confirm(
                        villageReader,
                        adjustment.adjustmentNo(),
                        new CommissionAdjustmentService.ConfirmRequest(
                                new BigDecimal("10.00"),
                                new BigDecimal("1.2500000000"),
                                "越权确认"
                        )
                ));
        assertEquals(ErrorCode.FORBIDDEN, adjustDenied.errorCode());
        BusinessException buyerReadDenied = assertThrows(BusinessException.class,
                () -> commissionAdjustmentService.accrual(
                        buyerId, configured.getOrderNo()
                ));
        assertEquals(ErrorCode.FORBIDDEN, buyerReadDenied.errorCode());

        CommissionAdjustmentService.AdjustmentResult confirmed =
                commissionAdjustmentService.confirm(
                        adminId,
                        adjustment.adjustmentNo(),
                        new CommissionAdjustmentService.ConfirmRequest(
                                new BigDecimal("10.00"),
                                new BigDecimal("1.2500000000"),
                                "按人工核定调整"
                        )
                );
        assertFalse(confirmed.replayed());
        assertEquals("CONFIRMED", confirmed.adjustment().status());
        assertAmount("10.00", confirmed.adjustment().baseReduction());
        assertAmount("1.25", confirmed.adjustment().adjustmentAmount());
        assertEquals(adminId, confirmed.adjustment().confirmedBy());
        assertEquals("按人工核定调整", confirmed.adjustment().confirmReason());
        assertNotNull(confirmed.adjustment().confirmedAt());
        CommissionAdjustmentService.AdjustmentResult replay =
                commissionAdjustmentService.confirm(
                        adminId,
                        adjustment.adjustmentNo(),
                        new CommissionAdjustmentService.ConfirmRequest(
                                new BigDecimal("10.00"),
                                new BigDecimal("1.2500000000"),
                                "按人工核定调整"
                        )
                );
        assertTrue(replay.replayed());
        BusinessException replayConflict = assertThrows(
                BusinessException.class,
                () -> commissionAdjustmentService.confirm(
                        adminId,
                        adjustment.adjustmentNo(),
                        new CommissionAdjustmentService.ConfirmRequest(
                                new BigDecimal("10.00"),
                                new BigDecimal("1.00"),
                                "按人工核定调整"
                        )
                )
        );
        assertEquals(ErrorCode.CONFLICT, replayConflict.errorCode());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event "
                        + "WHERE action_code = 'CONFIRM_COMMISSION_ADJUSTMENT' "
                        + "AND object_id = ?",
                adjustment.adjustmentNo()
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event "
                        + "WHERE action_code = 'ACTIVATE_COMMISSION_VERSION' "
                        + "AND object_id = ?",
                "VILLAGE_COMMISSION_ONE:" + newVersion.versionNo()
        ));

        paymentService.refund(
                configured.getOrderNo(),
                new BigDecimal("10.00"),
                "commission-refund-two"
        );
        CommissionAdjustmentRecord second = commissionAdjustmentService
                .adjustments(adminId, configured.getOrderNo()).stream()
                .filter(item -> "PENDING_CONFIRMATION".equals(item.status()))
                .findFirst()
                .orElseThrow();
        BusinessException overAdjusted = assertThrows(BusinessException.class,
                () -> commissionAdjustmentService.confirm(
                        adminId,
                        second.adjustmentNo(),
                        new CommissionAdjustmentService.ConfirmRequest(
                                new BigDecimal("21.00"),
                                new BigDecimal("1.00"),
                                "超过原成交基数"
                        )
                ));
        assertEquals(ErrorCode.CONFLICT, overAdjusted.errorCode());
        assertEquals("PENDING_CONFIRMATION", commissionAdjustmentService
                .adjustments(adminId, configured.getOrderNo()).stream()
                .filter(item -> item.adjustmentNo().equals(second.adjustmentNo()))
                .findFirst()
                .orElseThrow()
                .status());
    }

    @Test
    void commissionAccrualIncludesVirtualCurrencyAndExcludesFreight() {
        CommissionRuleRecord rule = commissionRuleService.createRule(
                adminId,
                new CommissionRuleService.RuleCreateRequest(
                        "PLATFORM_COMMISSION_MIXED",
                        "混合支付佣金规则",
                        "PLATFORM",
                        null
                )
        );
        CommissionRuleVersionRecord version =
                commissionRuleService.createVersion(
                        adminId,
                        rule.ruleCode(),
                        new CommissionRuleService.VersionCreateRequest(
                                new BigDecimal("0.06"),
                                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1),
                                null,
                                "混合支付测试比例"
                        )
                );
        commissionRuleService.activateVersion(
                adminId, rule.ruleCode(), version.versionNo()
        );
        OrderRecord order = createOrder(3, "commission-order-mixed");
        Map<String, String> payment = paymentService.createPayment(
                buyerId,
                order.getOrderNo(),
                "commission-payment-mixed"
        );
        String planNo = payment.get("paymentPlanNo");
        jdbcTemplate.update(
                "UPDATE payment_plan SET wechat_amount = 26.00, "
                        + "virtual_currency_amount = 10.00 WHERE payment_plan_no = ?",
                planNo
        );
        jdbcTemplate.update(
                "UPDATE payment_plan_component SET amount = 26.00 "
                        + "WHERE payment_plan_no = ? AND channel_type = 'WECHAT'",
                planNo
        );
        jdbcTemplate.update(
                "UPDATE payment_transaction SET amount = 26.00 "
                        + "WHERE payment_plan_no = ?",
                planNo
        );
        jdbcTemplate.update("""
                INSERT INTO payment_plan_component(
                    payment_plan_no, component_no, channel_type,
                    amount, status, result_summary
                ) VALUES (?, 2, 'VIRTUAL_CURRENCY', 10.00, 'SUCCESS', '测试已冻结并确认')
                """, planNo);
        paymentService.callback(
                payment.get("channelTransactionNo") + "|26.00|SUCCESS",
                "sandbox-valid"
        );
        assertAmount("36.00", orderService.get(order.getOrderNo()).getPaidAmount());
        CommissionAccrualRecord accrual = commissionAdjustmentService.accrual(
                adminId, order.getOrderNo()
        );
        assertAmount("20.00", accrual.productWechatAmount());
        assertAmount("10.00", accrual.productVirtualAmount());
        assertAmount("30.00", accrual.commissionBase());
        assertAmount("1.80", accrual.accruedAmount());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM commission_accrual WHERE order_no = ?",
                order.getOrderNo()
        ));
    }

    @Test
    void financeReportSeparatesFactsAndExportIsScopedAndAudited() throws Exception {
        LocalDateTime effectiveFrom =
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1);
        CommissionRuleRecord platformRule = commissionRuleService.createRule(
                adminId,
                new CommissionRuleService.RuleCreateRequest(
                        "FINANCE_PLATFORM_RULE",
                        "财务平台佣金规则",
                        "PLATFORM",
                        null
                )
        );
        CommissionRuleVersionRecord platformVersion =
                commissionRuleService.createVersion(
                        adminId,
                        platformRule.ruleCode(),
                        new CommissionRuleService.VersionCreateRequest(
                                new BigDecimal("0.05"),
                                effectiveFrom,
                                null,
                                "平台比例"
                        )
                );
        commissionRuleService.activateVersion(
                adminId, platformRule.ruleCode(), platformVersion.versionNo()
        );
        CommissionRuleRecord villageRule = commissionRuleService.createRule(
                adminId,
                new CommissionRuleService.RuleCreateRequest(
                        "FINANCE_VILLAGE_RULE",
                        "财务村庄佣金规则",
                        "VILLAGE",
                        villageOne
                )
        );
        CommissionRuleVersionRecord villageVersion =
                commissionRuleService.createVersion(
                        adminId,
                        villageRule.ruleCode(),
                        new CommissionRuleService.VersionCreateRequest(
                                new BigDecimal("0.125"),
                                effectiveFrom,
                                null,
                                "村庄比例"
                        )
                );
        commissionRuleService.activateVersion(
                adminId, villageRule.ruleCode(), villageVersion.versionNo()
        );

        OrderRecord paidVillageOne = createOrder(
                2, "finance-report-order-v1"
        );
        payOrder(paidVillageOne, "finance-report-payment-v1");
        paymentService.refund(
                paidVillageOne.getOrderNo(),
                new BigDecimal("13.00"),
                "finance-report-refund-1"
        );
        CommissionAdjustmentRecord confirmedAdjustment =
                commissionAdjustmentService.adjustments(
                        adminId, paidVillageOne.getOrderNo()
                ).get(0);
        commissionAdjustmentService.confirm(
                adminId,
                confirmedAdjustment.adjustmentNo(),
                new CommissionAdjustmentService.ConfirmRequest(
                        new BigDecimal("10.00"),
                        new BigDecimal("1.2500000000"),
                        "财务导出确认调整"
                )
        );
        paymentService.refund(
                paidVillageOne.getOrderNo(),
                new BigDecimal("5.00"),
                "finance-report-refund-2"
        );
        OrderRecord unpaidVillageOne = createOrder(
                1, "finance-report-order-unpaid"
        );

        long productVillageTwo = createAndPublishProduct(
                villageTwo, "西石茶叶", "8.00"
        );
        inventoryService.adjust(
                adminId, villageTwo, productVillageTwo, 10, 2, "初始化库存"
        );
        cartService.add(buyerId, villageTwo, productVillageTwo, 1);
        OrderRecord paidVillageTwo = orderService.create(
                buyerId,
                villageTwo,
                "finance-report-order-v2",
                buyerAddressId,
                null,
                null
        );
        payOrder(paidVillageTwo, "finance-report-payment-v2");

        // H2 CURRENT_TIMESTAMP follows the JVM timezone in this mode, while
        // production MySQL sessions are forced to UTC.
        Instant fromInclusive = Instant.now().minusSeconds(172800);
        Instant toExclusive = Instant.now().plusSeconds(172800);
        FinanceReportQueryService.FinanceReportQuery firstPage =
                new FinanceReportQueryService.FinanceReportQuery(
                        fromInclusive,
                        toExclusive,
                        null,
                        1,
                        2
                );
        var report = financeReportQueryService.report(adminId, firstPage);
        assertEquals(3, report.totalRows());
        assertEquals(2, report.returnedRows());
        assertEquals("ALL", report.effectiveScope());
        var summary = report.summary();
        assertEquals(3, summary.orderCount());
        assertEquals(2, summary.paidOrderCount());
        assertAmount("38.00", summary.goodsAmount());
        assertAmount("18.00", summary.freightAmount());
        assertAmount("56.00", summary.orderPayableAmount());
        assertAmount("40.00", summary.paidAmount());
        assertAmount("40.00", summary.paidWechatAmount());
        assertAmount("0.00", summary.paidVirtualAmount());
        assertAmount("18.00", summary.refundAmount());
        assertAmount("18.00", summary.refundWechatAmount());
        assertAmount("0.00", summary.refundVirtualAmount());
        assertAmount("28.00", summary.commissionBase());
        assertAmount("2.90", summary.accruedCommissionAmount());
        assertAmount("1.25", summary.confirmedCommissionAdjustmentAmount());
        assertEquals(1, summary.pendingCommissionAdjustmentCount());

        var secondPage = financeReportQueryService.report(
                adminId,
                new FinanceReportQueryService.FinanceReportQuery(
                        fromInclusive,
                        toExclusive,
                        null,
                        2,
                        2
                )
        );
        assertEquals(1, secondPage.returnedRows());
        var allRows = financeReportQueryService.report(
                adminId,
                new FinanceReportQueryService.FinanceReportQuery(
                        fromInclusive,
                        toExclusive,
                        null,
                        1,
                        100
                )
        ).rows();
        var villageOneRow = allRows.stream()
                .filter(row -> row.orderNo().equals(
                        paidVillageOne.getOrderNo()
                ))
                .findFirst()
                .orElseThrow();
        assertAmount("18.00", villageOneRow.refundAmount());
        assertEquals("CALCULATED", villageOneRow.accrualStatus());
        assertAmount("20.00", villageOneRow.commissionBase());
        assertAmount("2.50", villageOneRow.accruedCommissionAmount());
        assertAmount(
                "1.25",
                villageOneRow.confirmedCommissionAdjustmentAmount()
        );
        assertEquals(1L, villageOneRow.pendingCommissionAdjustmentCount());
        var unpaidRow = allRows.stream()
                .filter(row -> row.orderNo().equals(
                        unpaidVillageOne.getOrderNo()
                ))
                .findFirst()
                .orElseThrow();
        assertNull(unpaidRow.accrualStatus());
        assertAmount("0.00", unpaidRow.paidAmount());
        var villageTwoRow = allRows.stream()
                .filter(row -> row.orderNo().equals(
                        paidVillageTwo.getOrderNo()
                ))
                .findFirst()
                .orElseThrow();
        assertAmount("8.00", villageTwoRow.commissionBase());
        assertAmount("0.40", villageTwoRow.accruedCommissionAmount());

        var platformExport = financeReportExportService.export(
                adminId,
                new FinanceReportQueryService.FinanceReportQuery(
                        fromInclusive,
                        toExclusive,
                        null,
                        1,
                        100
                )
        );
        assertEquals(3, platformExport.task().rowCount());
        assertEquals("PLATFORM", platformExport.task().scopeType());
        assertTrue(platformExport.fileName().endsWith(".xlsx"));
        assertTrue(platformExport.content().length > 100);
        try (XSSFWorkbook workbook = new XSSFWorkbook(
                new ByteArrayInputStream(platformExport.content())
        )) {
            assertEquals(2, workbook.getNumberOfSheets());
            assertEquals("汇总", workbook.getSheetName(0));
            assertEquals("明细", workbook.getSheetName(1));
            assertEquals(3, workbook.getSheetAt(1).getLastRowNum());
        }
        assertEquals(
                platformExport.task().fileSha256(),
                scalarString(
                        "SELECT file_sha256 FROM finance_export_task "
                                + "WHERE export_no = ?",
                        platformExport.exportNo()
                )
        );
        assertEquals(
                1,
                count(
                        "SELECT COUNT(*) FROM finance_export_task "
                                + "WHERE export_no = ? AND operator_user_id = ? "
                                + "AND status = 'COMPLETED' AND row_count = 3",
                        platformExport.exportNo(),
                        adminId
                )
        );
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event "
                        + "WHERE action_code = 'EXPORT_FINANCE_REPORT' "
                        + "AND object_id = ?",
                platformExport.exportNo()
        ));

        long villageReader = insertUser("USR-FINANCE-REPORT-READER");
        grantVillage(villageReader, villageOne, "finance:report:read");
        var scopedReport = financeReportQueryService.report(
                villageReader,
                new FinanceReportQueryService.FinanceReportQuery(
                        fromInclusive,
                        toExclusive,
                        null,
                        1,
                        100
                )
        );
        assertEquals(2, scopedReport.totalRows());
        assertAmount("30.00", scopedReport.summary().goodsAmount());
        assertAmount("42.00", scopedReport.summary().orderPayableAmount());
        assertAmount("26.00", scopedReport.summary().paidAmount());
        assertAmount("18.00", scopedReport.summary().refundAmount());
        assertAmount("20.00", scopedReport.summary().commissionBase());
        assertAmount("2.50", scopedReport.summary().accruedCommissionAmount());

        BusinessException crossVillage = assertThrows(
                BusinessException.class,
                () -> financeReportQueryService.report(
                        villageReader,
                        new FinanceReportQueryService.FinanceReportQuery(
                                fromInclusive,
                                toExclusive,
                                villageTwo,
                                1,
                                100
                        )
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, crossVillage.errorCode());
        BusinessException exportDenied = assertThrows(
                BusinessException.class,
                () -> financeReportExportService.export(
                        villageReader,
                        new FinanceReportQueryService.FinanceReportQuery(
                                fromInclusive,
                                toExclusive,
                                villageOne,
                                1,
                                100
                        )
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, exportDenied.errorCode());

        jdbcTemplate.update("""
                INSERT INTO org_role_permission(role_id, permission_id)
                SELECT role.id, permission.id
                FROM org_role role
                JOIN org_permission permission
                  ON permission.permission_code = 'finance:report:export'
                WHERE role.role_code LIKE 'TEST_VILLAGE_ROLE_%'
                  AND EXISTS (
                      SELECT 1 FROM org_user_role user_role
                      WHERE user_role.role_id = role.id
                        AND user_role.user_id = ?
                  )
                """, villageReader);
        var villageExport = financeReportExportService.export(
                villageReader,
                new FinanceReportQueryService.FinanceReportQuery(
                        fromInclusive,
                        toExclusive,
                        null,
                        1,
                        100
                )
        );
        assertEquals(2, villageExport.task().rowCount());
        assertEquals("VILLAGES", villageExport.task().scopeType());
        assertEquals(
                "VILLAGES:" + villageOne,
                villageExport.task().effectiveScope()
        );
        BusinessException crossVillageExport = assertThrows(
                BusinessException.class,
                () -> financeReportExportService.export(
                        villageReader,
                        new FinanceReportQueryService.FinanceReportQuery(
                                fromInclusive,
                                toExclusive,
                                villageTwo,
                                1,
                                100
                        )
                )
        );
        assertEquals(
                ErrorCode.FORBIDDEN,
                crossVillageExport.errorCode()
        );
        BusinessException buyerDenied = assertThrows(
                BusinessException.class,
                () -> financeReportQueryService.report(
                        buyerId,
                        new FinanceReportQueryService.FinanceReportQuery(
                                fromInclusive,
                                toExclusive,
                                null,
                                1,
                                100
                        )
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, buyerDenied.errorCode());
        assertEquals(2, count(
                "SELECT COUNT(*) FROM audit_event "
                        + "WHERE action_code = 'EXPORT_FINANCE_REPORT'"
        ));
    }

    @Test
    void dailyPaymentReconciliationIsIdempotentAndBuildsHumanQueue() {
        OrderRecord firstOrder = createOrder(
                2, "reconciliation-order-one"
        );
        Map<String, String> firstPayment = paymentService.createPayment(
                buyerId,
                firstOrder.getOrderNo(),
                "reconciliation-payment-one"
        );
        paymentService.callback(
                firstPayment.get("channelTransactionNo")
                        + "|26.00|SUCCESS",
                "sandbox-valid"
        );
        jdbcTemplate.update(
                "UPDATE payment_transaction SET amount = 25.00 "
                        + "WHERE channel_transaction_no = ?",
                firstPayment.get("channelTransactionNo")
        );
        paymentService.refund(
                firstOrder.getOrderNo(),
                new BigDecimal("5.00"),
                "reconciliation-refund-one"
        );

        OrderRecord secondOrder = createPaidOrder(
                1,
                "reconciliation-order-two",
                "reconciliation-payment-two"
        );
        String secondChannelTransaction = scalarString("""
                SELECT transaction.channel_transaction_no
                FROM payment_transaction transaction
                JOIN payment_plan plan
                  ON plan.payment_plan_no = transaction.payment_plan_no
                WHERE plan.order_no = ?
                """, secondOrder.getOrderNo());
        jdbcTemplate.update(
                "UPDATE payment_transaction SET status = 'CLOSED' "
                        + "WHERE channel_transaction_no = ?",
                secondChannelTransaction
        );

        paymentGateway.create(
                "ORD-CHANNEL-ONLY", new BigDecimal("7.00")
        );
        paymentGateway.refund(new PaymentGateway.RefundCommand(
                "RFD-CHANNEL-ONLY",
                firstOrder.getOrderNo(),
                firstPayment.get("paymentPlanNo"),
                "SANDBOX-MERCHANT",
                new BigDecimal("3.00")
        ));
        jdbcTemplate.update("""
                INSERT INTO payment_plan(
                    payment_plan_no, order_no, user_id, village_id,
                    amount, channel, status, idempotency_key,
                    merchant_config_id, merchant_config_no,
                    merchant_config_version, composition_version,
                    wechat_amount, virtual_currency_amount
                ) VALUES (
                    'PAY-PLATFORM-ONLY', 'ORD-PLATFORM-ONLY', ?, ?,
                    4.00, 'WECHAT_SANDBOX', 'PAID', 'reconciliation-platform-only',
                    NULL, 'SANDBOX-MERCHANT', 1, 1, 4.00, 0.00
                )
                """, buyerId, villageOne);
        jdbcTemplate.update("""
                INSERT INTO payment_transaction(
                    transaction_no, payment_plan_no, channel_transaction_no,
                    amount, status, component_no, channel,
                    merchant_config_no, paid_at
                ) VALUES (
                    'TXN-PLATFORM-ONLY', 'PAY-PLATFORM-ONLY', NULL,
                    4.00, 'SUCCESS', 1, 'WECHAT',
                    'SANDBOX-MERCHANT', CURRENT_TIMESTAMP
                )
                """);

        LocalDate businessDate = LocalDate.now(ZoneOffset.UTC);
        // H2 defaults to the JVM timezone; keep platform facts aligned with
        // the UTC business day used by reconciliation.
        jdbcTemplate.update(
                "UPDATE payment_transaction SET created_at = ?",
                LocalDateTime.now(ZoneOffset.UTC)
        );
        jdbcTemplate.update(
                "UPDATE refund_transaction SET created_at = ?",
                LocalDateTime.now(ZoneOffset.UTC)
        );
        var firstRun = dailyPaymentReconciliationService.run(
                adminId,
                new DailyPaymentReconciliationService.DailyRunRequest(
                        businessDate,
                        "WECHAT_SANDBOX",
                        null
                )
        );
        assertFalse(firstRun.replayed());
        assertEquals(3, firstRun.batch().channelPaymentCount());
        assertEquals(3, firstRun.batch().platformPaymentCount());
        assertEquals(0, firstRun.batch().matchedPaymentCount());
        assertEquals(2, firstRun.batch().channelRefundCount());
        assertEquals(1, firstRun.batch().platformRefundCount());
        assertEquals(1, firstRun.batch().matchedRefundCount());
        assertEquals(5, firstRun.batch().discrepancyCount());
        assertEquals(5, firstRun.currentOpenCount());
        assertEquals(6, firstRun.items().size());
        assertEquals(1, firstRun.items().stream()
                .filter(item -> "AMOUNT_MISMATCH".equals(
                        item.differenceType()
                )).count());
        assertEquals(1, firstRun.items().stream()
                .filter(item -> "STATUS_MISMATCH".equals(
                        item.differenceType()
                )).count());
        assertEquals(2, firstRun.items().stream()
                .filter(item -> "CHANNEL_ONLY".equals(
                        item.differenceType()
                )).count());
        assertEquals(1, firstRun.items().stream()
                .filter(item -> "PLATFORM_ONLY".equals(
                        item.differenceType()
                )).count());
        assertEquals(1, firstRun.items().stream()
                .filter(item -> "MATCHED".equals(
                        item.differenceType()
                )).count());

        var replay = dailyPaymentReconciliationService.run(
                adminId,
                new DailyPaymentReconciliationService.DailyRunRequest(
                        businessDate,
                        "WECHAT_SANDBOX",
                        null
                )
        );
        assertTrue(replay.replayed());
        assertEquals(firstRun.batch().batchNo(), replay.batch().batchNo());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM payment_reconciliation_batch"
        ));
        assertEquals(6, count(
                "SELECT COUNT(*) FROM payment_reconciliation"
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event "
                        + "WHERE action_code = 'RUN_PAYMENT_RECONCILIATION'"
        ));

        long reader = insertUser("USR-RECONCILIATION-READER");
        grantPlatformPermissions(
                reader,
                "RECONCILIATION_READ_ROLE",
                "payment:reconciliation:read"
        );
        assertEquals(5, reconciliationQueueService.queue(
                reader, "OPEN", null, 100
        ).size());
        BusinessException runDenied = assertThrows(BusinessException.class,
                () -> dailyPaymentReconciliationService.run(
                        reader,
                        new DailyPaymentReconciliationService.DailyRunRequest(
                                businessDate,
                                "WECHAT_SANDBOX",
                                null
                        )
                ));
        assertEquals(ErrorCode.FORBIDDEN, runDenied.errorCode());

        var openItem = firstRun.items().stream()
                .filter(item -> "OPEN".equals(item.status()))
                .findFirst()
                .orElseThrow();
        BusinessException resolveDenied = assertThrows(
                BusinessException.class,
                () -> reconciliationQueueService.resolve(
                        reader,
                        openItem.itemNo(),
                        new PaymentReconciliationQueueService.ResolutionRequest(
                                "越权处理"
                        )
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, resolveDenied.errorCode());
        var resolved = reconciliationQueueService.resolve(
                adminId,
                openItem.itemNo(),
                new PaymentReconciliationQueueService.ResolutionRequest(
                        "人工核验渠道凭证后确认差异"
                )
        );
        assertFalse(resolved.replayed());
        assertEquals("RESOLVED", resolved.item().status());
        assertTrue(reconciliationQueueService.resolve(
                adminId,
                openItem.itemNo(),
                new PaymentReconciliationQueueService.ResolutionRequest(
                        "人工核验渠道凭证后确认差异"
                )
        ).replayed());
        var replayAfterResolution = dailyPaymentReconciliationService.run(
                adminId,
                new DailyPaymentReconciliationService.DailyRunRequest(
                        businessDate,
                        "WECHAT_SANDBOX",
                        null
                )
        );
        assertEquals(4, replayAfterResolution.currentOpenCount());
        assertEquals("RESOLVED", replayAfterResolution.items().stream()
                .filter(item -> item.itemNo().equals(openItem.itemNo()))
                .findFirst()
                .orElseThrow()
                .status());
        assertAmount("25.00", scalarDecimal(
                "SELECT amount FROM payment_transaction "
                        + "WHERE channel_transaction_no = ?",
                firstPayment.get("channelTransactionNo")
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event "
                        + "WHERE action_code = "
                        + "'RESOLVE_PAYMENT_RECONCILIATION_ITEM' "
                        + "AND object_id = ?",
                openItem.itemNo()
        ));
    }

    @Test
    void monthlyCommissionCheckDetectsIntegrityIssuesWithinVillageScope() {
        CommissionRuleRecord rule = commissionRuleService.createRule(
                adminId,
                new CommissionRuleService.RuleCreateRequest(
                        "MONTHLY_COMMISSION_CHECK",
                        "月佣金核对规则",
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
                                "月佣金核对比例"
                        )
                );
        commissionRuleService.activateVersion(
                adminId, rule.ruleCode(), version.versionNo()
        );
        OrderRecord validOrder = createPaidOrder(
                2,
                "monthly-check-order-one",
                "monthly-check-payment-one"
        );
        OrderRecord missingAccrualOrder = createPaidOrder(
                1,
                "monthly-check-order-two",
                "monthly-check-payment-two"
        );
        jdbcTemplate.update(
                "UPDATE commission_accrual SET commission_base = 19.00 "
                        + "WHERE order_no = ?",
                validOrder.getOrderNo()
        );
        jdbcTemplate.update(
                "DELETE FROM commission_accrual WHERE order_no = ?",
                missingAccrualOrder.getOrderNo()
        );

        YearMonth month = YearMonth.now(ZoneOffset.UTC);
        var result = commissionMonthlyReconciliationService.check(
                adminId, month, null
        );
        assertFalse(result.balanced());
        assertEquals(1, result.totals().accrualCount());
        assertEquals(1, result.totals().missingAccrualCount());
        assertEquals(2, result.totals().issueCount());
        assertAmount("19.00", result.totals().commissionBase());
        assertAmount("2.50", result.totals().accruedCommissionAmount());
        assertTrue(result.issues().stream().anyMatch(issue ->
                "BASE_MISMATCH".equals(issue.issueType())
        ));
        assertTrue(result.issues().stream().anyMatch(issue ->
                "MISSING_ACCRUAL".equals(issue.issueType())
                        && missingAccrualOrder.getOrderNo().equals(
                                issue.orderNo()
                        )
        ));

        long villageReader = insertUser("USR-COMMISSION-MONTH-READER");
        grantVillage(
                villageReader, villageOne, "finance:commission:read"
        );
        var scoped = commissionMonthlyReconciliationService.check(
                villageReader, month, null
        );
        assertEquals(2, scoped.totals().issueCount());
        BusinessException crossVillage = assertThrows(
                BusinessException.class,
                () -> commissionMonthlyReconciliationService.check(
                        villageReader, month, villageTwo
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, crossVillage.errorCode());
        BusinessException futureMonth = assertThrows(
                BusinessException.class,
                () -> commissionMonthlyReconciliationService.check(
                        adminId, month.plusMonths(1), null
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, futureMonth.errorCode());
    }

    @Test
    void villageManagerReplacementAndPlatformSupervisionAreSeparated() {
        long supervisor = insertUser("USR-VILLAGE-SUPERVISOR");
        grantPlatformPermissions(
                supervisor,
                "VILLAGE_SUPERVISOR_ROLE",
                "village:supervision:read",
                "village:manager:manage",
                "village:operations:read",
                "order:manage",
                "order:read",
                "aftersale:manage",
                "logistics:manage"
        );

        OrderRecord shippedOrder = createPaidOrder(
                1,
                "village-ops-shipped-order",
                "village-ops-shipped-payment"
        );
        OrderRecord pendingOrder = createPaidOrder(
                1,
                "village-ops-pending-order",
                "village-ops-pending-payment"
        );
        Long pendingItemId = jdbcTemplate.queryForObject(
                "SELECT id FROM sales_order_item WHERE order_id = ?",
                Long.class,
                pendingOrder.getId()
        );
        String aftersaleEvidence = insertFileMetadata(
                buyerId,
                villageOne,
                "VILLAGE-OPS-EVIDENCE",
                "image/png"
        );
        AftersaleRecord pendingAftersale = aftersaleService.create(
                buyerId,
                pendingOrder.getOrderNo(),
                pendingItemId,
                "REISSUE",
                "少发一件",
                List.of(aftersaleEvidence)
        );
        jdbcTemplate.update(
                "UPDATE inventory_stock SET warning_threshold = 25 "
                        + "WHERE product_id = ?",
                productA
        );

        BusinessException supervisorShipDenied = assertThrows(
                BusinessException.class,
                () -> logisticsService.createPackage(
                        supervisor,
                        shippedOrder.getOrderNo(),
                        "SF",
                        "SF-SUPERVISOR-DENIED"
                )
        );
        assertEquals(
                ErrorCode.FORBIDDEN, supervisorShipDenied.errorCode()
        );
        BusinessException supervisorAftersaleDenied = assertThrows(
                BusinessException.class,
                () -> aftersaleService.processReissue(
                        supervisor,
                        pendingAftersale.getAftersaleNo(),
                        1,
                        "平台越权补发"
                )
        );
        assertEquals(
                ErrorCode.FORBIDDEN, supervisorAftersaleDenied.errorCode()
        );
        assertEquals(1, aftersaleService.listForAdmin(
                supervisor, villageOne, "PENDING", 50
        ).size());

        long managerOne = insertUser("USR-VILLAGE-MANAGER-ONE");
        VillageManagerAssignmentRecord first =
                villageManagerAssignmentService.assign(
                        adminId,
                        villageOne,
                        new VillageManagerAssignmentService.AssignRequest(
                                managerOne,
                                null,
                                null,
                                "任命第一位村级负责人"
                        )
                );
        assertEquals("ACTIVE", first.status());
        assertEquals("VILLAGE_MANAGER", first.roleCode());
        BusinessException overlap = assertThrows(
                BusinessException.class,
                () -> villageManagerAssignmentService.assign(
                        adminId,
                        villageOne,
                        new VillageManagerAssignmentService.AssignRequest(
                                managerOne,
                                null,
                                null,
                                "重复授权"
                        )
                )
        );
        assertEquals(ErrorCode.CONFLICT, overlap.errorCode());

        VillageManagerAssignmentRecord scheduledSecond =
                villageManagerAssignmentService.assign(
                        adminId,
                        villageTwo,
                        new VillageManagerAssignmentService.AssignRequest(
                                managerOne,
                                LocalDateTime.now(ZoneOffset.UTC).plusDays(1),
                                null,
                                "预约未来负责第二村"
                        )
                );
        assertEquals("ACTIVE", scheduledSecond.status());
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(
                BusinessException.class,
                () -> villageOperationsDashboardService.dashboard(
                        managerOne,
                        villageTwo,
                        Instant.now().minusSeconds(3600),
                        Instant.now().plusSeconds(3600)
                )
        ).errorCode());

        Instant fromInclusive = Instant.now().minusSeconds(172800);
        Instant toExclusive = Instant.now().plusSeconds(172800);
        var supervisedDashboard =
                villageOperationsDashboardService.dashboard(
                        supervisor,
                        villageOne,
                        fromInclusive,
                        toExclusive
                );
        assertEquals("SUPERVISION", supervisedDashboard.accessMode());
        assertEquals(2L, supervisedDashboard.metrics().getOrderCount());
        assertEquals(2L, supervisedDashboard.metrics().getPaidOrderCount());
        assertEquals(
                2L,
                supervisedDashboard.metrics().getPendingShipmentCount()
        );
        assertEquals(
                1L,
                supervisedDashboard.metrics().getPendingAftersaleCount()
        );
        assertEquals(
                1L,
                supervisedDashboard.metrics().getInventoryWarningCount()
        );
        assertEquals(
                2L,
                supervisedDashboard.metrics().getActiveManagerCount()
        );
        var managerDashboard =
                villageOperationsDashboardService.dashboard(
                        managerOne,
                        villageOne,
                        fromInclusive,
                        toExclusive
                );
        assertEquals("OPERATIONS", managerDashboard.accessMode());
        String firstPackage = logisticsService.createPackage(
                managerOne,
                shippedOrder.getOrderNo(),
                "SF",
                "SF-VILLAGE-MANAGER-ONE"
        );
        assertNotNull(firstPackage);
        assertEquals("SHIPPED", orderService.get(
                shippedOrder.getOrderNo()
        ).getDeliveryStatus());

        long managerTwo = insertUser("USR-VILLAGE-MANAGER-TWO");
        VillageManagerAssignmentRecord second =
                villageManagerAssignmentService.replace(
                        adminId,
                        first.assignmentNo(),
                        new VillageManagerAssignmentService.AssignRequest(
                                managerTwo,
                                null,
                                null,
                                "更换村级负责人"
                        )
                );
        assertEquals("ACTIVE", second.status());
        assertEquals(
                "REPLACED",
                villageManagerAssignmentService.list(
                        supervisor, villageOne
                ).stream()
                        .filter(item -> item.assignmentNo().equals(
                                first.assignmentNo()
                        ))
                        .findFirst()
                        .orElseThrow()
                        .status()
        );
        BusinessException oldManagerDenied = assertThrows(
                BusinessException.class,
                () -> villageOperationsDashboardService.dashboard(
                        managerOne,
                        villageOne,
                        fromInclusive,
                        toExclusive
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, oldManagerDenied.errorCode());
        assertEquals(
                "OPERATIONS",
                villageOperationsDashboardService.dashboard(
                        managerTwo,
                        villageOne,
                        fromInclusive,
                        toExclusive
                ).accessMode()
        );
        assertEquals(1, logisticsService.listPackagesForAdmin(
                managerTwo, shippedOrder.getOrderNo()
        ).size());
        assertEquals(villageOne, scalarLong(
                "SELECT village_id FROM sales_order WHERE order_no = ?",
                shippedOrder.getOrderNo()
        ));
        String secondPackage = logisticsService.createPackage(
                managerTwo,
                pendingOrder.getOrderNo(),
                "YTO",
                "YT-VILLAGE-MANAGER-TWO"
        );
        assertNotNull(secondPackage);
        assertEquals("OPERATIONS", villageOperationsDashboardService.dashboard(
                managerTwo, villageOne, fromInclusive, toExclusive
        ).accessMode());

        var revoked = villageManagerAssignmentService.revoke(
                adminId,
                second.assignmentNo(),
                "结束负责人授权"
        );
        assertFalse(revoked.replayed());
        assertEquals("REVOKED", revoked.assignment().status());
        BusinessException revokedManagerDenied = assertThrows(
                BusinessException.class,
                () -> villageOperationsDashboardService.dashboard(
                        managerTwo,
                        villageOne,
                        fromInclusive,
                        toExclusive
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, revokedManagerDenied.errorCode());
        assertEquals(
                "SUPERVISION",
                villageOperationsDashboardService.dashboard(
                        supervisor,
                        villageOne,
                        fromInclusive,
                        toExclusive
                ).accessMode()
        );
        assertEquals(1, count(
                "SELECT COUNT(*) FROM audit_event "
                        + "WHERE action_code = 'REPLACE_VILLAGE_MANAGER' "
                        + "AND object_id = ? AND reason LIKE ?",
                second.assignmentNo(),
                "%;previousAssignment=" + first.assignmentNo()
        ));
    }

    private OrderRecord createOrder(int quantity, String idempotencyKey) {
        cartService.add(buyerId, villageOne, productA, quantity);
        return orderService.create(
                buyerId, villageOne, idempotencyKey, buyerAddressId, null, null
        );
    }

    private OrderRecord createPaidOrder(int quantity, String orderIdempotencyKey, String paymentIdempotencyKey) {
        OrderRecord order = createOrder(quantity, orderIdempotencyKey);
        payOrder(order, paymentIdempotencyKey);
        return order;
    }

    private void payOrder(OrderRecord order, String paymentIdempotencyKey) {
        Map<String, String> created = paymentService.createPayment(
                buyerId, order.getOrderNo(), paymentIdempotencyKey
        );
        paymentService.callback(
                created.get("channelTransactionNo") + "|" + created.get("amount") + "|SUCCESS",
                "sandbox-valid"
        );
    }

    private long createAndPublishProduct(long villageId, String name, String price) {
        ProductRecord created = productService.create(adminId, buildProduct(villageId, name, price));
        attachProductMedia(adminId, villageId, created.getId(), created.getProductNo());
        productPublicationService.publish(adminId, created.getId());
        return created.getId();
    }

    private CartItemView findCartItem(long userId, long villageId, long productId) {
        return cartService.list(userId, villageId).stream()
                .filter(item -> item.getProductId() == productId)
                .findFirst()
                .orElseThrow();
    }

    private String insertFileMetadata(long ownerUserId, long villageId, String fileKey, String mime) {
        String sha256 = String.format("%64s", Integer.toHexString(fileKey.hashCode()))
                .replace(' ', '0');
        return insertFileMetadataWithSha(ownerUserId, villageId, fileKey, mime, sha256);
    }

    private String insertFileMetadataWithSha(
            long ownerUserId,
            long villageId,
            String fileKey,
            String mime,
            String sha256
    ) {
        String fileNo = ("FIL-" + fileKey).replace("-", "");
        if (fileNo.length() > 64) {
            fileNo = fileNo.substring(0, 64);
        }
        jdbcTemplate.update("""
                INSERT INTO file_metadata(
                    file_no, object_key, original_name, mime_type, size_bytes, sha256,
                    owner_user_id, village_id, business_type, sensitivity, scan_status, status
                ) VALUES (?, ?, 'asset.bin', ?, 128, ?, ?, ?, 'PRODUCT_ASSET', 'INTERNAL', 'CLEAN', 'ACTIVE')
                """, fileNo, "p2/media/" + fileNo + ".bin", mime, sha256, ownerUserId, villageId);
        return fileNo;
    }

    private String insertUnscopedFileMetadata(
            long ownerUserId,
            String fileKey,
            String mime
    ) {
        String fileNo = ("FIL-" + fileKey).replace("-", "");
        if (fileNo.length() > 64) {
            fileNo = fileNo.substring(0, 64);
        }
        jdbcTemplate.update("""
                INSERT INTO file_metadata(
                    file_no, object_key, original_name, mime_type, size_bytes, sha256,
                    owner_user_id, business_type, sensitivity, scan_status, status
                ) VALUES (?, ?, 'evidence.bin', ?, 128, ?, ?, 'AFTERSALE_EVIDENCE', 'INTERNAL', 'CLEAN', 'ACTIVE')
                """,
                fileNo,
                "p2/evidence/" + fileNo + ".bin",
                mime,
                "e".repeat(64),
                ownerUserId
        );
        return fileNo;
    }

    private void attachProductMedia(long ownerUserId, long villageId, long productId, String fileKey) {
        String fileNo = insertFileMetadata(ownerUserId, villageId, "MEDIA-" + fileKey, "image/png");
        productService.replaceMedia(ownerUserId, productId, List.of(fileNo));
    }

    private ProductRecord buildProduct(long villageId, String name, String price) {
        ProductRecord product = new ProductRecord();
        product.setVillageId(villageId);
        product.setCategoryId(categoryId);
        product.setName(name);
        product.setOrigin("广东省梅州市平远县");
        product.setPackageDescription("普通包装");
        product.setUnit("斤");
        product.setSalePrice(new BigDecimal(price));
        return product;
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
        jdbcTemplate.update("DELETE FROM product_category WHERE category_code <> 'AGRI'");
        jdbcTemplate.update("DELETE FROM sensitive_word_rule_history");
        jdbcTemplate.update("DELETE FROM sensitive_word_rule WHERE word <> '违禁'");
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
        jdbcTemplate.update("DELETE FROM identity_teacher_profile");
        jdbcTemplate.update("DELETE FROM identity_user_address");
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

    private long insertTeacherProfile(long userId, String teacherNo, String status) {
        jdbcTemplate.update("""
                INSERT INTO identity_teacher_profile(
                    teacher_no, user_id, organization_id, prebuilt_name,
                    mobile_hash, status, activated_at
                ) VALUES (
                    ?, ?, 1, ?, ?, ?,
                    CASE WHEN ? = 'ACTIVE' THEN CURRENT_TIMESTAMP ELSE NULL END
                )
                """,
                teacherNo,
                userId,
                teacherNo,
                "teacher-" + teacherNo,
                status,
                status
        );
        return jdbcTemplate.queryForObject(
                "SELECT id FROM identity_teacher_profile WHERE teacher_no = ?",
                Long.class,
                teacherNo
        );
    }

    private TeacherWalletService.WalletCommand walletCommand(
            String amount,
            String businessType,
            String businessNo,
            String reason
    ) {
        return new TeacherWalletService.WalletCommand(
                new BigDecimal(amount),
                businessType,
                businessNo,
                reason,
                adminId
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

    private void grantPlatformPermissions(
            long userId,
            String roleCode,
            String... permissionCodes
    ) {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES (?, ?, 'ACTIVE')
                """, roleCode, roleCode);
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = ?", Long.class, roleCode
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
                    subject_type, subject_id, scope_type, permission_code, effect, effective_from
                ) VALUES ('USER', ?, 'PLATFORM', NULL, 'ALLOW', ?)
                """, userId, effectiveFrom());
    }

    private void grantVillage(long userId, long villageId, String... permissionCodes) {
        String roleCode = "TEST_VILLAGE_ROLE_" + userId + "_" + villageId;
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES (?, '测试村级角色', 'ACTIVE')
                """, roleCode);
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = ?",
                Long.class, roleCode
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
        assignManagerForTest(userId, villageId, roleCode);
    }

    private void assignManagerForTest(
            long userId,
            long villageId,
            String roleCode
    ) {
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = ?",
                Long.class,
                roleCode
        );
        jdbcTemplate.update("""
                INSERT INTO village_manager_assignment(
                    village_id, village_manager_assignment_no, user_id,
                    role_id, effective_from, status, changed_by, change_reason
                ) VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?, '测试负责人授权')
                """,
                villageId,
                "VMA-TEST-" + userId + "-" + villageId + "-" + roleCode,
                userId,
                roleId,
                effectiveFrom(),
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

    private BigDecimal scalarDecimal(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, BigDecimal.class, args);
    }

    private long scalarLong(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + " but was " + actual);
    }

    private static LocalDateTime effectiveFrom() {
        return LocalDateTime.now(ZoneOffset.UTC).minusDays(1);
    }
}













