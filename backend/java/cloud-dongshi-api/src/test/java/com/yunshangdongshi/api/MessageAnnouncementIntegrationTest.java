package com.yunshangdongshi.api;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.system.application.AnnouncementService;
import com.yunshangdongshi.system.application.AnnouncementService.AnnouncementCommand;
import com.yunshangdongshi.system.application.DisabledSubscriptionMessageGateway;
import com.yunshangdongshi.system.application.MessageCenterService;
import com.yunshangdongshi.system.application.SubscriptionDeliveryException;
import com.yunshangdongshi.system.application.SubscriptionMessageDeliveryService;
import com.yunshangdongshi.system.application.UserMessageService;
import com.yunshangdongshi.system.application.UserMessageService.BusinessMessageCommand;
import com.yunshangdongshi.task.application.AsyncTaskWorker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:message_p5;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=filesystem:../../../database/migrations",
        "app.payment.provider=sandbox",
        "app.product.schedule.enabled=false",
        "app.notification.provider=sandbox",
        "app.notification.subscription-max-attempts=2",
        "app.worker.enabled=false",
        "app.worker.batch-size=1",
        "app.worker.retry-delay=PT0.001S",
        "app.worker.payment-timeout.enabled=false",
        "app.worker.reconciliation.enabled=false",
        "app.security.jwt.secret=0123456789abcdef0123456789abcdef",
        "app.security.jwt.issuer=test",
        "app.security.jwt.access-token-ttl=PT15M",
        "app.security.jwt.refresh-token-ttl=P7D",
        "app.security.phone.encryption-key-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.security.phone.hmac-key=0123456789abcdef0123456789abcdef"
})
class MessageAnnouncementIntegrationTest {
    @Autowired
    private AnnouncementService announcementService;

    @Autowired
    private UserMessageService userMessageService;

    @Autowired
    private MessageCenterService messageCenterService;

    @Autowired
    private SubscriptionMessageDeliveryService deliveryService;

    @Autowired
    private AsyncTaskWorker worker;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long platformAdminId;
    private long villageOneId;
    private long villageTwoId;
    private long villageOneManagerId;
    private long villageTwoManagerId;
    private long gacAdminId;
    private long userId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM announcement_read");
        jdbcTemplate.update("DELETE FROM subscription_message_delivery");
        jdbcTemplate.update("DELETE FROM user_message");
        jdbcTemplate.update("DELETE FROM announcement");
        jdbcTemplate.update("DELETE FROM async_task_attempt");
        jdbcTemplate.update("DELETE FROM async_task");
        jdbcTemplate.update("DELETE FROM village_manager_assignment");
        jdbcTemplate.update("""
                DELETE FROM org_role_permission
                WHERE role_id IN (
                    SELECT id FROM org_role
                    WHERE role_code = 'TEST_MESSAGE_PLATFORM'
                )
                """);
        jdbcTemplate.update("""
                DELETE FROM org_role
                WHERE role_code = 'TEST_MESSAGE_PLATFORM'
                """);
        jdbcTemplate.update("DELETE FROM org_data_scope");
        jdbcTemplate.update("DELETE FROM org_user_role");
        jdbcTemplate.update("DELETE FROM identity_user");
        jdbcTemplate.update("DELETE FROM village");
        jdbcTemplate.update("DELETE FROM audit_event");

        villageOneId = insertVillage("V-MSG-1", "陵水村");
        villageTwoId = insertVillage("V-MSG-2", "东石村");
        platformAdminId = insertUser("USR-MSG-PLATFORM");
        grantPlatformRole(
                platformAdminId,
                "TEST_MESSAGE_PLATFORM",
                "announcement:read",
                "announcement:publisher:platform",
                "announcement:supervise",
                "message:admin:read",
                "message:admin:delivery:retry"
        );
        villageOneManagerId = insertUser("USR-MSG-V1");
        villageTwoManagerId = insertUser("USR-MSG-V2");
        grantVillageManager(villageOneManagerId, villageOneId);
        grantVillageManager(villageTwoManagerId, villageTwoId);
        gacAdminId = insertUser("USR-MSG-GAC");
        assignStandardRole(gacAdminId, "GAC_ADMIN");
        grantPlatformScope(gacAdminId);
        userId = insertUser("USR-MSG-USER");
    }

    @Test
    void announcementScopePublisherAndSupervisionAreEnforced() {
        var platform = announcementService.create(
                platformAdminId,
                command(
                        "平台公告",
                        "PLATFORM",
                        "PLATFORM",
                        null
                )
        );
        announcementService.publish(
                platformAdminId,
                platform.announcementNo()
        );
        var villageTarget = announcementService.create(
                platformAdminId,
                command(
                        "指定村公告",
                        "PLATFORM",
                        "VILLAGE",
                        villageOneId
                )
        );
        announcementService.publish(
                platformAdminId,
                villageTarget.announcementNo()
        );
        var village = announcementService.create(
                villageOneManagerId,
                command(
                        "陵水村活动",
                        "VILLAGE",
                        "VILLAGE",
                        villageOneId
                )
        );
        var publishedVillage = announcementService.publish(
                villageOneManagerId,
                village.announcementNo()
        );
        assertEquals("陵水村", publishedVillage.publisherName());
        var automobile = announcementService.create(
                gacAdminId,
                command(
                        "广汽车型优惠",
                        "AUTOMOBILE",
                        "AUTOMOBILE",
                        null
                )
        );
        announcementService.publish(gacAdminId, automobile.announcementNo());

        assertEquals(1, announcementService.listPublic(
                "GENERAL", null, 1, 20
        ).total());
        assertEquals(3, announcementService.listPublic(
                "GENERAL", villageOneId, 1, 20
        ).total());
        assertEquals(1, announcementService.listPublic(
                "GENERAL", villageTwoId, 1, 20
        ).total());
        assertEquals(1, announcementService.listPublic(
                "AUTOMOBILE", null, 1, 20
        ).total());
        assertTrue(announcementService.getPublic(
                automobile.announcementNo(),
                "AUTOMOBILE",
                null
        ).publisherName().equals("广汽工作台"));

        BusinessException crossVillage = assertThrows(
                BusinessException.class,
                () -> announcementService.create(
                        villageTwoManagerId,
                        command(
                                "越村公告",
                                "VILLAGE",
                                "VILLAGE",
                                villageOneId
                        )
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, crossVillage.errorCode());
        BusinessException platformAsVillage = assertThrows(
                BusinessException.class,
                () -> announcementService.create(
                        platformAdminId,
                        command(
                                "平台代村级发布",
                                "VILLAGE",
                                "VILLAGE",
                                villageOneId
                        )
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, platformAsVillage.errorCode());
        BusinessException gacWrongScope = assertThrows(
                BusinessException.class,
                () -> announcementService.create(
                        gacAdminId,
                        command(
                                "广汽错误全平台",
                                "AUTOMOBILE",
                                "PLATFORM",
                                null
                        )
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, gacWrongScope.errorCode());

        assertEquals(1, announcementService.listAdmin(
                gacAdminId, null, null, null, 1, 20
        ).total());
        assertFalse(announcementService.listAdmin(
                villageTwoManagerId, null, null, null, 1, 20
        ).items().stream().anyMatch(item ->
                item.announcementNo().equals(village.announcementNo())
        ));
        var offShelf = announcementService.offShelf(
                platformAdminId,
                village.announcementNo(),
                "平台监督下架"
        );
        assertEquals("OFF_SHELF", offShelf.status());
        assertEquals(2, announcementService.listPublic(
                "GENERAL", villageOneId, 1, 20
        ).total());
    }

    @Test
    void inboxAggregatesBusinessAndScopedAnnouncementsWithUnreadState() {
        var messageCreated = userMessageService.createBusinessMessage(
                businessCommand(
                        userId,
                        "ORDER",
                        "ORD-1001",
                        false,
                        null
                )
        );
        var duplicate = userMessageService.createBusinessMessage(
                businessCommand(
                        userId,
                        "ORDER",
                        "ORD-1001",
                        false,
                        null
                )
        );
        assertTrue(messageCreated.created());
        assertFalse(duplicate.created());
        assertEquals(messageCreated.messageNo(), duplicate.messageNo());

        var platform = announcementService.create(
                platformAdminId,
                command("平台公告", "PLATFORM", "PLATFORM", null)
        );
        announcementService.publish(platformAdminId, platform.announcementNo());
        var village = announcementService.create(
                villageOneManagerId,
                command(
                        "陵水村公告",
                        "VILLAGE",
                        "VILLAGE",
                        villageOneId
                )
        );
        announcementService.publish(villageOneManagerId, village.announcementNo());

        var inboxOne = messageCenterService.inbox(
                userId,
                "GENERAL",
                villageOneId,
                1,
                20
        );
        assertEquals(3, inboxOne.total());
        assertEquals(3, messageCenterService.unreadCount(
                userId,
                "GENERAL",
                villageOneId
        ));
        assertEquals(2, messageCenterService.inbox(
                userId,
                "GENERAL",
                villageTwoId,
                1,
                20
        ).total());

        messageCenterService.markRead(
                userId,
                "BUSINESS",
                messageCreated.messageNo(),
                "GENERAL",
                villageOneId
        );
        messageCenterService.markRead(
                userId,
                "ANNOUNCEMENT",
                village.announcementNo(),
                "GENERAL",
                villageOneId
        );
        messageCenterService.markRead(
                userId,
                "ANNOUNCEMENT",
                village.announcementNo(),
                "GENERAL",
                villageOneId
        );
        assertEquals(1, messageCenterService.unreadCount(
                userId,
                "GENERAL",
                villageOneId
        ));
        long otherUserId = insertUser("USR-MSG-OTHER");
        BusinessException foreignMessage = assertThrows(
                BusinessException.class,
                () -> messageCenterService.markRead(
                        otherUserId,
                        "BUSINESS",
                        messageCreated.messageNo(),
                        "GENERAL",
                        villageOneId
                )
        );
        assertEquals(ErrorCode.NOT_FOUND, foreignMessage.errorCode());
    }

    @Test
    void subscriptionSandboxRetainsStationHistoryAndFailureRetry() throws Exception {
        DisabledSubscriptionMessageGateway disabled =
                new DisabledSubscriptionMessageGateway();
        SubscriptionDeliveryException disabledError = assertThrows(
                SubscriptionDeliveryException.class,
                () -> disabled.send(
                        new com.yunshangdongshi.system.application
                                .SubscriptionMessageGateway.DeliveryRequest(
                                1L,
                                "TEMPLATE",
                                null,
                                "ORDER",
                                "ORD-1",
                                "消息"
                        )
                )
        );
        assertFalse(disabledError.retryable());
        assertEquals("CHANNEL_DISABLED", disabledError.errorCode());

        var success = userMessageService.createBusinessMessage(
                businessCommand(
                        userId,
                        "PAYMENT",
                        "PAY-1001",
                        true,
                        "TEST_OK"
                )
        );
        assertEquals("PENDING", success.subscriptionDelivery().status());
        worker.pollOnce();
        var sent = deliveryService.listDeliveries(
                platformAdminId,
                "SENT",
                1,
                20
        );
        assertEquals(1, sent.total());
        assertEquals(1, sent.items().get(0).attemptCount());
        assertEquals(1, messageCenterService.unreadCount(
                userId, "GENERAL", null
        ));

        String failureMessageNo = "ORD-RETRY-1";
        var failure = userMessageService.createBusinessMessage(
                businessCommand(
                        userId,
                        "ORDER",
                        failureMessageNo,
                        true,
                        "TEST_FAILURE"
                )
        );
        String deliveryNo = failure.subscriptionDelivery().deliveryNo();
        worker.pollOnce();
        var retryWait = jdbcTemplate.queryForObject("""
                SELECT status FROM subscription_message_delivery
                WHERE delivery_no = ?
                """, String.class, deliveryNo);
        assertEquals("RETRY_WAIT", retryWait);
        Thread.sleep(5);
        worker.pollOnce();
        var failed = jdbcTemplate.queryForObject("""
                SELECT status FROM subscription_message_delivery
                WHERE delivery_no = ?
                """, String.class, deliveryNo);
        assertEquals("FAILED", failed);
        assertEquals(2, count("""
                SELECT attempt_count FROM subscription_message_delivery
                WHERE delivery_no = ?
                """, deliveryNo));
        assertEquals("UNREAD", jdbcTemplate.queryForObject("""
                SELECT status FROM user_message WHERE message_no = ?
                """, String.class, failure.messageNo()));

        var retried = deliveryService.retryManually(
                platformAdminId,
                deliveryNo
        );
        assertEquals("PENDING", retried.getStatus());
        assertEquals(1, retried.getRetrySequence());
        assertTrue(count("""
                SELECT COUNT(*) FROM async_task
                WHERE task_type = 'SUBSCRIPTION_MESSAGE_SEND'
                  AND business_no = ?
                """, deliveryNo + "-R1") == 1);
        var status = deliveryService.channelStatus(platformAdminId);
        assertEquals("sandbox", status.provider());
        assertFalse(status.productionEnabled());
    }

    private AnnouncementCommand command(
            String title,
            String publisherType,
            String targetScope,
            Long targetVillageId
    ) {
        return new AnnouncementCommand(
                title,
                title + "摘要",
                title + "正文",
                publisherType,
                targetScope,
                targetVillageId
        );
    }

    private BusinessMessageCommand businessCommand(
            long targetUserId,
            String businessType,
            String businessNo,
            boolean subscriptionRequested,
            String templateCode
    ) {
        return new BusinessMessageCommand(
                targetUserId,
                businessType,
                businessNo,
                "业务消息",
                "业务事实已更新",
                "/pages/orders/index",
                subscriptionRequested,
                templateCode,
                subscriptionRequested ? "/pages/orders/index" : null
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

    private void grantPlatformRole(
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
        grantPlatformScope(userId);
    }

    private void assignStandardRole(long userId, String roleCode) {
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
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1)
        );
    }

    private void grantVillageManager(long userId, long villageId) {
        assignStandardRole(userId, "VILLAGE_MANAGER");
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type, target_village_id,
                    permission_code, effect, effective_from
                ) VALUES ('USER', ?, 'VILLAGE', ?, NULL, 'ALLOW', ?)
                """,
                userId,
                villageId,
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1)
        );
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = 'VILLAGE_MANAGER'",
                Long.class
        );
        jdbcTemplate.update("""
                INSERT INTO village_manager_assignment(
                    village_id, village_manager_assignment_no, user_id,
                    role_id, effective_from, status, changed_by, change_reason
                ) VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?, '消息公告测试授权')
                """,
                villageId,
                "VMA-MSG-" + userId + "-" + villageId,
                userId,
                roleId,
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1),
                userId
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

    private int count(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }
}
