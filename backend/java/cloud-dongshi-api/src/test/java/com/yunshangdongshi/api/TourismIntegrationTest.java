package com.yunshangdongshi.api;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.tourism.application.TourismContentService;
import com.yunshangdongshi.tourism.application.TourismContentService.AdminContentDetailView;
import com.yunshangdongshi.tourism.application.TourismContentService.CategoryCommand;
import com.yunshangdongshi.tourism.application.TourismContentService.CategoryUpdateCommand;
import com.yunshangdongshi.tourism.application.TourismContentService.ContentCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:tourism_p5;MODE=MySQL;DB_CLOSE_DELAY=-1",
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
class TourismIntegrationTest {
    private static final List<String> SEEDED_CATEGORIES = List.of(
            "ATTRACTION",
            "TRAVEL_GUIDE",
            "FOOD",
            "LODGING",
            "FARM_EXPERIENCE",
            "FESTIVAL_EVENT"
    );

    @Autowired
    private TourismContentService service;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long platformAdminId;
    private long villageOneId;
    private long villageTwoId;
    private long villageOneManagerId;
    private long villageTwoManagerId;
    private long regularUserId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("""
                DELETE FROM org_role_permission
                WHERE role_id IN (
                    SELECT id FROM org_role
                    WHERE role_code = 'TEST_TOURISM_PLATFORM'
                )
                """);
        jdbcTemplate.update("""
                DELETE FROM org_role
                WHERE role_code = 'TEST_TOURISM_PLATFORM'
                """);
        jdbcTemplate.update("DELETE FROM tourism_review");
        jdbcTemplate.update("DELETE FROM tourism_content_revision");
        jdbcTemplate.update("DELETE FROM tourism_content");
        jdbcTemplate.update("""
                DELETE FROM tourism_category
                WHERE category_code NOT IN ('ATTRACTION', 'TRAVEL_GUIDE', 'FOOD',
                    'LODGING', 'FARM_EXPERIENCE', 'FESTIVAL_EVENT')
                """);
        jdbcTemplate.update("DELETE FROM village_manager_assignment");
        jdbcTemplate.update("DELETE FROM org_data_scope");
        jdbcTemplate.update("DELETE FROM org_user_role");
        jdbcTemplate.update("DELETE FROM identity_user");
        jdbcTemplate.update("DELETE FROM village");
        jdbcTemplate.update("DELETE FROM audit_event");

        platformAdminId = insertUser("USR-TOUR-PLATFORM");
        grantPlatformTourism(platformAdminId);
        grantPlatformScope(platformAdminId);

        villageOneId = insertVillage("V-TOUR-1", "陵水村");
        villageTwoId = insertVillage("V-TOUR-2", "东石村");
        villageOneManagerId = insertUser("USR-TOUR-V1");
        villageTwoManagerId = insertUser("USR-TOUR-V2");
        regularUserId = insertUser("USR-TOUR-REGULAR");
        grantVillageManager(villageOneManagerId, villageOneId);
        grantVillageManager(villageTwoManagerId, villageTwoId);
    }

    @Test
    void categoriesAreSeededAndOnlyPlatformCanConfigureThem() {
        var publicCategories = service.listPublicCategories();
        assertEquals(6, publicCategories.size());
        assertTrue(publicCategories.stream()
                .anyMatch(category -> "FESTIVAL_EVENT".equals(category.categoryCode())
                        && "节庆及活动".equals(category.categoryName())
                        && category.categoryId() != null));
        assertEquals(6, service.listAdminCategories(villageOneManagerId).size());

        BusinessException villageCreate = assertThrows(
                BusinessException.class,
                () -> service.createCategory(
                        villageOneManagerId,
                        new CategoryCommand(
                                "NIGHT_TOUR",
                                "夜游",
                                10,
                                "ACTIVE"
                        )
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, villageCreate.errorCode());
        BusinessException invalidCode = assertThrows(
                BusinessException.class,
                () -> service.createCategory(
                        platformAdminId,
                        new CategoryCommand("bad-code", "非法编码", 10, "ACTIVE")
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, invalidCode.errorCode());

        var created = service.createCategory(
                platformAdminId,
                new CategoryCommand("NIGHT_TOUR", "夜游", 10, "ACTIVE")
        );
        assertEquals("NIGHT_TOUR", created.categoryCode());
        var updated = service.updateCategory(
                platformAdminId,
                "NIGHT_TOUR",
                new CategoryUpdateCommand("夜游与灯光", 11, "DISABLED")
        );
        assertEquals("夜游与灯光", updated.categoryName());
        assertEquals("DISABLED", updated.status());
        assertEquals(6, service.listPublicCategories().size());
    }

    @Test
    void publicContentRequiresReviewAndEveryEditCreatesImmutableVersion() {
        long categoryId = categoryId("TRAVEL_GUIDE");
        BusinessException missingSource = assertThrows(
                BusinessException.class,
                () -> service.createContent(
                        platformAdminId,
                        command(
                                "PUBLIC",
                                null,
                                categoryId,
                                "缺少来源",
                                " ",
                                null,
                                null
                        )
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, missingSource.errorCode());

        AdminContentDetailView created = service.createContent(
                platformAdminId,
                command(
                        "PUBLIC",
                        null,
                        categoryId,
                        "东石镇冬季旅游攻略",
                        "平远县文旅资料",
                        null,
                        null
                )
        );
        String contentNo = created.summary().contentNo();
        assertEquals("DRAFT", created.summary().status());
        assertEquals(1, created.currentRevision().revisionNo());
        assertEquals("DRAFT", created.currentRevision().reviewStatus());
        BusinessException hidden = assertThrows(
                BusinessException.class,
                () -> service.getPublicContent(contentNo)
        );
        assertEquals(ErrorCode.NOT_FOUND, hidden.errorCode());

        service.submitReview(platformAdminId, contentNo);
        BusinessException earlyPublish = assertThrows(
                BusinessException.class,
                () -> service.publish(platformAdminId, contentNo)
        );
        assertEquals(ErrorCode.CONFLICT, earlyPublish.errorCode());
        service.review(platformAdminId, contentNo, true, "来源已核对");
        AdminContentDetailView firstPublished =
                service.publish(platformAdminId, contentNo);
        assertEquals("PUBLISHED", firstPublished.summary().status());
        assertEquals("PUBLISHED", firstPublished.currentRevision().reviewStatus());
        var firstPublic = service.getPublicContent(contentNo);
        assertEquals(1, firstPublic.revisionNo());
        assertEquals("平远县文旅资料", firstPublic.sourceName());
        BusinessException villageOffShelfPublic = assertThrows(
                BusinessException.class,
                () -> service.offShelf(
                        villageOneManagerId,
                        contentNo,
                        "村级账号不能下架公共内容"
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, villageOffShelfPublic.errorCode());

        AdminContentDetailView updated = service.updateContent(
                platformAdminId,
                contentNo,
                command(
                        "PUBLIC",
                        null,
                        categoryId,
                        "东石镇冬季旅游攻略（更新）",
                        "平远县文旅资料",
                        null,
                        null
                )
        );
        assertEquals(2, updated.currentRevision().revisionNo());
        assertEquals("DRAFT", updated.currentRevision().reviewStatus());
        assertEquals("PUBLISHED", updated.summary().status());
        assertEquals("东石镇冬季旅游攻略", service.getPublicContent(contentNo).title());

        service.submitReview(platformAdminId, contentNo);
        service.review(platformAdminId, contentNo, true, "更新内容已复核");
        AdminContentDetailView secondPublished =
                service.publish(platformAdminId, contentNo);
        assertEquals(2, secondPublished.publishedRevision().revisionNo());
        assertEquals(
                "东石镇冬季旅游攻略（更新）",
                service.getPublicContent(contentNo).title()
        );
        assertEquals("SUPERSEDED",
                secondPublished.revisions().stream()
                        .filter(item -> item.revisionNo() == 1)
                        .findFirst()
                        .orElseThrow()
                        .reviewStatus());
        assertEquals(2, count("SELECT COUNT(*) FROM tourism_content_revision"));
        assertTrue(secondPublished.reviews().stream()
                .anyMatch(review -> "PUBLISH".equals(review.actionCode())));
    }

    @Test
    void villageManagerPublishesOwnContentAndPlatformHasPostPublishSupervision() {
        long categoryId = categoryId("FOOD");
        AdminContentDetailView villageContent = service.createContent(
                villageOneManagerId,
                command(
                        "VILLAGE",
                        villageOneId,
                        categoryId,
                        "陵水村农家菜",
                        "陵水村委提供",
                        null,
                        null
                )
        );
        String contentNo = villageContent.summary().contentNo();
        assertEquals("DRAFT", villageContent.summary().status());
        AdminContentDetailView published =
                service.publish(villageOneManagerId, contentNo);
        assertEquals("PUBLISHED", published.summary().status());
        assertEquals("VILLAGE", published.summary().scopeType());
        assertEquals(1, service.listPublicContents(
                "农家菜",
                "FOOD",
                villageOneId,
                1,
                20
        ).total());

        BusinessException platformVillageCreate = assertThrows(
                BusinessException.class,
                () -> service.createContent(
                        platformAdminId,
                        command(
                                "VILLAGE",
                                villageOneId,
                                categoryId,
                                "平台代发村级内容",
                                "不应通过",
                                null,
                                null
                        )
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, platformVillageCreate.errorCode());
        BusinessException crossVillageWrite = assertThrows(
                BusinessException.class,
                () -> service.updateContent(
                        villageTwoManagerId,
                        contentNo,
                        command(
                                "VILLAGE",
                                villageOneId,
                                categoryId,
                                "越权修改",
                                "测试来源",
                                null,
                                null
                        )
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, crossVillageWrite.errorCode());
        BusinessException crossVillageRead = assertThrows(
                BusinessException.class,
                () -> service.getAdminContent(villageTwoManagerId, contentNo)
        );
        assertEquals(ErrorCode.FORBIDDEN, crossVillageRead.errorCode());
        assertFalse(service.listAdminContents(
                villageTwoManagerId,
                null,
                null,
                null,
                null,
                null,
                1,
                20
        ).items().stream().anyMatch(item -> contentNo.equals(item.contentNo())));

        AdminContentDetailView offShelf = service.offShelf(
                platformAdminId,
                contentNo,
                "平台监督发现来源说明不完整"
        );
        assertEquals("OFF_SHELF", offShelf.summary().status());
        assertEquals("PLATFORM", offShelf.summary().offShelfSource());
        assertEquals(0, service.listPublicContents(
                null, null, villageOneId, 1, 20
        ).total());
        BusinessException villageRepublish = assertThrows(
                BusinessException.class,
                () -> service.publish(villageOneManagerId, contentNo)
        );
        assertEquals(ErrorCode.FORBIDDEN, villageRepublish.errorCode());

        AdminContentDetailView corrected = service.updateContent(
                villageOneManagerId,
                contentNo,
                command(
                        "VILLAGE",
                        villageOneId,
                        categoryId,
                        "陵水村农家菜",
                        "陵水村委及经营户共同确认",
                        null,
                        null
                )
        );
        assertEquals(2, corrected.currentRevision().revisionNo());
        service.review(platformAdminId, contentNo, true, "整改内容已核实");
        AdminContentDetailView republished =
                service.publish(platformAdminId, contentNo);
        assertEquals("PUBLISHED", republished.summary().status());
        assertEquals(2, republished.publishedRevision().revisionNo());
        assertEquals(null, republished.summary().offShelfSource());
    }

    @Test
    void expiredContentIsHiddenWithoutDeletingHistory() {
        long categoryId = categoryId("FESTIVAL_EVENT");
        AdminContentDetailView created = service.createContent(
                platformAdminId,
                command(
                        "PUBLIC",
                        null,
                        categoryId,
                        "节庆活动",
                        "平远县文旅资料",
                        Instant.now().minusSeconds(60),
                        Instant.now().plusSeconds(3600)
                )
        );
        String contentNo = created.summary().contentNo();
        service.submitReview(platformAdminId, contentNo);
        service.review(platformAdminId, contentNo, true, null);
        service.publish(platformAdminId, contentNo);
        assertNotNull(service.getPublicContent(contentNo));

        jdbcTemplate.update("""
                UPDATE tourism_content_revision
                SET valid_until = ?
                WHERE content_id = (
                    SELECT id FROM tourism_content WHERE content_no = ?
                )
                """,
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1),
                contentNo
        );
        BusinessException expired = assertThrows(
                BusinessException.class,
                () -> service.getPublicContent(contentNo)
        );
        assertEquals(ErrorCode.NOT_FOUND, expired.errorCode());
        assertEquals(0, service.listPublicContents(
                null, null, null, 1, 20
        ).total());
        assertEquals("PUBLISHED",
                service.getAdminContent(platformAdminId, contentNo)
                        .summary().status());
        assertEquals(1, count("SELECT COUNT(*) FROM tourism_content_revision"));
        assertEquals(3, count("""
                SELECT COUNT(*) FROM tourism_review
                WHERE content_id = (
                    SELECT id FROM tourism_content WHERE content_no = ?
                )
                """, contentNo));
    }

    private ContentCommand command(
            String scopeType,
            Long villageId,
            long categoryId,
            String title,
            String sourceName,
            Instant validFrom,
            Instant validUntil
    ) {
        return new ContentCommand(
                scopeType,
                villageId,
                categoryId,
                title,
                title + "摘要",
                title + "正文内容",
                null,
                sourceName,
                null,
                null,
                validFrom,
                validUntil
        );
    }

    private long categoryId(String categoryCode) {
        Long value = jdbcTemplate.queryForObject(
                "SELECT id FROM tourism_category WHERE category_code = ?",
                Long.class,
                categoryCode
        );
        return value == null ? 0 : value;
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

    private void grantPlatformTourism(long userId) {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                VALUES ('TEST_TOURISM_PLATFORM', '测试文旅平台角色', 'ACTIVE')
                """);
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = 'TEST_TOURISM_PLATFORM'",
                Long.class
        );
        jdbcTemplate.update("""
                INSERT INTO org_role_permission(role_id, permission_id)
                SELECT ?, id FROM org_permission
                WHERE permission_code IN (
                    'tourism:read', 'tourism:manage', 'tourism:review'
                )
                """, roleId);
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
                ) VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?, '文旅集成测试负责人授权')
                """,
                villageId,
                "VMA-TOUR-" + userId + "-" + villageId,
                userId,
                roleId,
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1),
                userId
        );
    }

    private int count(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }
}
