package com.yunshangdongshi.api;

import com.yunshangdongshi.automobile.application.AutomobileCatalogService;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.BrandCommand;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.BrandView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.ColorCommand;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.ColorView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.ModelCommand;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.ModelDetailView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.PageResult;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.PriceCommand;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.PriceView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.VersionCommand;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.ConsultationCommand;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.FollowUpView;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.LeadDetailView;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.ReminderConfigCommand;
import com.yunshangdongshi.automobile.application.AutomobileInquiryService.TestDriveCommand;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService.CampaignCommand;
import com.yunshangdongshi.automobile.application.AutomobileCampaignService.RegistrationCommand;
import com.yunshangdongshi.automobile.application.AutomobileReportExportService;
import com.yunshangdongshi.automobile.application.AutomobileReportExportService.ExportCommand;
import com.yunshangdongshi.automobile.application.AutomobileReportService;
import com.yunshangdongshi.automobile.application.AutomobileReportService.ReportQuery;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:automobile_p5;MODE=MySQL;DB_CLOSE_DELAY=-1",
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
class AutomobileIntegrationTest {
    @Autowired
    private AutomobileCatalogService service;

    @Autowired
    private AutomobileInquiryService inquiryService;

    @Autowired
    private AutomobileCampaignService campaignService;

    @Autowired
    private AutomobileReportService reportService;

    @Autowired
    private AutomobileReportExportService reportExportService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long gacAdminId;
    private long platformAdminId;
    private long regularUserId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM automobile_export_task");
        jdbcTemplate.update("DELETE FROM automobile_campaign_registration");
        jdbcTemplate.update("DELETE FROM automobile_campaign_version");
        jdbcTemplate.update("DELETE FROM automobile_campaign");
        jdbcTemplate.update("DELETE FROM automobile_model_view");
        jdbcTemplate.update("DELETE FROM automobile_lead_follow_up");
        jdbcTemplate.update("DELETE FROM automobile_test_drive");
        jdbcTemplate.update("DELETE FROM automobile_consultation");
        jdbcTemplate.update("DELETE FROM automobile_lead");
        jdbcTemplate.update("DELETE FROM automobile_price_source");
        jdbcTemplate.update("DELETE FROM automobile_model_image");
        jdbcTemplate.update("DELETE FROM automobile_model_color");
        jdbcTemplate.update("DELETE FROM automobile_model_version");
        jdbcTemplate.update("DELETE FROM automobile_model");
        jdbcTemplate.update("DELETE FROM automobile_brand");
        jdbcTemplate.update("DELETE FROM file_metadata");
        jdbcTemplate.update("DELETE FROM audit_event");
        jdbcTemplate.update("DELETE FROM org_data_scope");
        jdbcTemplate.update("DELETE FROM org_user_role");
        jdbcTemplate.update("DELETE FROM identity_user");
        jdbcTemplate.update("""
                UPDATE automobile_reminder_config
                SET enabled = 0, unfollowed_hours = NULL, updated_by = NULL
                WHERE config_code = 'GAC_LEAD_FOLLOW_UP'
                """);

        gacAdminId = insertUser("USR-AUTO-GAC");
        assignRole(gacAdminId, "GAC_ADMIN");
        grantPlatformScope(gacAdminId);
        platformAdminId = insertUser("USR-AUTO-PLATFORM");
        assignReadOnlyRole(platformAdminId);
        grantPlatformScope(platformAdminId);
        regularUserId = insertUser("USR-AUTO-REGULAR");
    }

    @Test
    void gacBrandModelAssetsPricesAndOffShelfPreserveRelations() {
        BrandView brand = service.createBrand(
                gacAdminId, new BrandCommand("广汽传祺", 1, null)
        );
        assertNotNull(brand.id());
        assertEquals("GAC", brand.brandGroup());
        assertEquals("ACTIVE", brand.status());

        String firstImage = insertImageFile(gacAdminId);
        String secondImage = insertImageFile(gacAdminId);
        ModelDetailView model = service.createModel(
                gacAdminId,
                new ModelCommand(
                        brand.id(),
                        "SUV",
                        "测试车型 A",
                        "紧凑型 SUV",
                        "车型说明",
                        "{\"lengthMm\":4600,\"seats\":5}",
                        1
                )
        );
        assertEquals("DRAFT", model.status());
        assertEquals(2, service.replaceMedia(
                gacAdminId, model.modelNo(), List.of(firstImage, secondImage)
        ).size());

        ColorView color = service.addColor(
                gacAdminId,
                model.modelNo(),
                new ColorCommand("珍珠白", "#FFFFFF", 1, null)
        );
        assertEquals("#FFFFFF", color.colorHex());
        assertEquals(1, service.addVersion(
                gacAdminId,
                model.modelNo(),
                new VersionCommand("260T 自动智享版", 2026, 1, null)
        ).sortOrder());

        PriceView guide = service.recordPrice(
                gacAdminId,
                model.modelNo(),
                new PriceCommand(
                        "GUIDE_PRICE",
                        new BigDecimal("18.98"),
                        "广汽官方指导价",
                        "https://example.invalid/guide",
                        Instant.parse("2026-12-26T08:00:00Z")
                )
        );
        assertEquals("广汽官方指导价", guide.sourceName());
        assertNotNull(guide.quotedAt());
        service.recordPrice(
                gacAdminId,
                model.modelNo(),
                new PriceCommand(
                        "DEALER_QUOTE",
                        new BigDecimal("17.50"),
                        "经销商报价单",
                        null,
                        Instant.parse("2026-12-26T09:00:00Z")
                )
        );

        ModelDetailView published = service.publishModel(gacAdminId, model.modelNo());
        assertEquals("ON_SHELF", published.status());
        PageResult<?> publicPage = service.listPublicModels(
                "测试", brand.id(), "SUV", 1, 20
        );
        assertEquals(1, publicPage.total());
        ModelDetailView publicDetail = service.getPublicModel(model.modelNo());
        assertEquals(model.modelId(), publicDetail.modelId());
        assertNotNull(publicDetail.modelId());
        assertEquals(2, publicDetail.images().size());
        assertEquals(1, publicDetail.colors().size());
        assertEquals(1, publicDetail.versions().size());
        assertEquals(2, publicDetail.latestPrices().size());
        assertTrue(publicDetail.priceHistory().isEmpty());
        assertEquals("车型说明", publicDetail.description());

        ModelDetailView offShelf = service.offShelfModel(gacAdminId, model.modelNo());
        assertEquals("OFF_SHELF", offShelf.status());
        assertNotNull(offShelf.offShelfAt());
        assertEquals(0, service.listPublicModels(
                null, null, null, 1, 20
        ).total());
        BusinessException hidden = assertThrows(
                BusinessException.class,
                () -> service.getPublicModel(model.modelNo())
        );
        assertEquals(ErrorCode.NOT_FOUND, hidden.errorCode());

        ModelDetailView adminDetail = service.getAdminModel(
                platformAdminId, model.modelNo()
        );
        assertEquals("OFF_SHELF", adminDetail.status());
        assertEquals(2, adminDetail.images().size());
        assertEquals(1, adminDetail.colors().size());
        assertEquals(1, adminDetail.versions().size());
        assertEquals(2, adminDetail.priceHistory().size());
        assertEquals(2, count("SELECT COUNT(*) FROM automobile_model_image"));
        assertEquals(1, count("SELECT COUNT(*) FROM automobile_model_color"));
        assertEquals(1, count("SELECT COUNT(*) FROM automobile_model_version"));
        assertEquals(2, count("SELECT COUNT(*) FROM automobile_price_source"));
    }

    @Test
    void priceSourceAndModelValidationRejectInvalidData() {
        BrandView brand = service.createBrand(
                gacAdminId, new BrandCommand("广汽埃安", 2, null)
        );
        BusinessException duplicateBrand = assertThrows(
                BusinessException.class,
                () -> service.createBrand(gacAdminId, new BrandCommand("广汽埃安", 3, null))
        );
        assertEquals(ErrorCode.CONFLICT, duplicateBrand.errorCode());

        BusinessException badParameters = assertThrows(
                BusinessException.class,
                () -> service.createModel(
                        gacAdminId,
                        new ModelCommand(brand.id(), "轿车", "参数非法", null, null, "not-json", 0)
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, badParameters.errorCode());

        ModelDetailView model = service.createModel(
                gacAdminId,
                new ModelCommand(brand.id(), "轿车", "测试车型 B", null, null, null, 0)
        );
        BusinessException missingSource = assertThrows(
                BusinessException.class,
                () -> service.recordPrice(
                        gacAdminId, model.modelNo(),
                        new PriceCommand("GUIDE_PRICE", new BigDecimal("10.00"),
                                " ", null, Instant.now())
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, missingSource.errorCode());
        BusinessException invalidAmount = assertThrows(
                BusinessException.class,
                () -> service.recordPrice(
                        gacAdminId, model.modelNo(),
                        new PriceCommand("GUIDE_PRICE", BigDecimal.ZERO,
                                "官方来源", null, Instant.now())
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, invalidAmount.errorCode());
        BusinessException missingTime = assertThrows(
                BusinessException.class,
                () -> service.recordPrice(
                        gacAdminId, model.modelNo(),
                        new PriceCommand("GUIDE_PRICE", new BigDecimal("10.00"),
                                "官方来源", null, null)
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, missingTime.errorCode());
        BusinessException invalidType = assertThrows(
                BusinessException.class,
                () -> service.recordPrice(
                        gacAdminId, model.modelNo(),
                        new PriceCommand("MSRP", new BigDecimal("10.00"),
                                "官方来源", null, Instant.now())
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, invalidType.errorCode());

        service.addColor(
                gacAdminId, model.modelNo(),
                new ColorCommand("曜石黑", "#000000", 1, null)
        );
        BusinessException duplicateColor = assertThrows(
                BusinessException.class,
                () -> service.addColor(
                        gacAdminId, model.modelNo(),
                        new ColorCommand("曜石黑", "#000000", 2, null)
                )
        );
        assertEquals(ErrorCode.CONFLICT, duplicateColor.errorCode());
    }

    @Test
    void publicSearchFiltersBrandCategoryKeywordAndDisabledBrands() {
        BrandView suvBrand = service.createBrand(
                gacAdminId, new BrandCommand("广汽传祺", 1, null)
        );
        BrandView disabledBrand = service.createBrand(
                gacAdminId, new BrandCommand("广汽本田", 2, null)
        );
        ModelDetailView suv = service.createModel(
                gacAdminId,
                new ModelCommand(suvBrand.id(), "SUV", "热销 SUV", "搜索关键词甲", null, null, 0)
        );
        ModelDetailView sedan = service.createModel(
                gacAdminId,
                new ModelCommand(suvBrand.id(), "轿车", "热销轿车", "搜索关键词乙", null, null, 0)
        );
        ModelDetailView hidden = service.createModel(
                gacAdminId,
                new ModelCommand(disabledBrand.id(), "MPV", "停用品牌车型", "搜索关键词丙", null, null, 0)
        );
        service.publishModel(gacAdminId, suv.modelNo());
        service.publishModel(gacAdminId, sedan.modelNo());
        service.publishModel(gacAdminId, hidden.modelNo());
        service.updateBrand(
                gacAdminId, disabledBrand.brandNo(),
                new BrandCommand("广汽本田", 2, "DISABLED")
        );

        assertEquals(2, service.listPublicModels("热销", null, null, 1, 20).total());
        assertEquals(1, service.listPublicModels("SUV", null, "SUV", 1, 20).total());
        assertEquals(1, service.listPublicModels("关键词乙", null, null, 1, 20).total());
        assertEquals(1, service.listPublicModels(null, suvBrand.id(), "轿车", 1, 20).total());
        assertEquals(List.of("SUV", "轿车"), service.listPublicCategories());
        assertTrue(service.listPublicBrands().stream()
                .noneMatch(brand -> brand.brandNo().equals(disabledBrand.brandNo())));
        assertEquals(3, service.listAdminModels(
                platformAdminId, null, null, null, null, 1, 20
        ).total());
        assertEquals(3, service.listAdminModels(
                platformAdminId, null, null, null, "ON_SHELF", 1, 20
        ).total());
        assertFalse(service.listAdminModels(
                platformAdminId, "停用品牌", null, null, null, 1, 20
        ).items().isEmpty());
    }

    @Test
    void permissionsSeparateGacMaintenancePlatformReadAndRegularReject() {
        assertTrue(service.listAdminModels(
                platformAdminId, null, null, null, null, 1, 20
        ).items().isEmpty());
        BusinessException platformManage = assertThrows(
                BusinessException.class,
                () -> service.createBrand(
                        platformAdminId, new BrandCommand("平台不应维护", 1, null)
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, platformManage.errorCode());
        BusinessException regularRead = assertThrows(
                BusinessException.class,
                () -> service.listAdminModels(regularUserId, null, null, null, null, 1, 20)
        );
        assertEquals(ErrorCode.FORBIDDEN, regularRead.errorCode());
        BusinessException regularManage = assertThrows(
                BusinessException.class,
                () -> service.createBrand(
                        regularUserId, new BrandCommand("无权限品牌", 1, null)
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, regularManage.errorCode());
        assertTrue(service.createBrand(
                gacAdminId, new BrandCommand("广汽传祺", 1, null)
        ).brandGroup().equals("GAC"));
    }

    @Test
    void consultationAndTestDriveMergeLeadButKeepIndependentRecords() {
        BrandView brand = service.createBrand(
                gacAdminId, new BrandCommand("广汽传祺", 1, null)
        );
        ModelDetailView model = service.createModel(
                gacAdminId,
                new ModelCommand(brand.id(), "SUV", "咨询试驾车型", null, null, null, 0)
        );
        service.publishModel(gacAdminId, model.modelNo());
        long modelId = modelId(model.modelNo());
        String mobile = "13800001234";

        var first = inquiryService.createConsultation(
                regularUserId,
                new ConsultationCommand(modelId, "张三", mobile, "想了解自动挡配置")
        );
        var second = inquiryService.createConsultation(
                regularUserId,
                new ConsultationCommand(null, "张三", mobile, "想了解金融方案")
        );
        var testDrive = inquiryService.createTestDrive(
                regularUserId,
                new TestDriveCommand(modelId, "张三", mobile, "周末上午", "希望试驾")
        );

        assertEquals(first.leadNo(), second.leadNo());
        assertEquals(first.leadNo(), testDrive.leadNo());
        assertFalse(first.consultationNo().equals(second.consultationNo()));
        assertEquals("REQUESTED", testDrive.status());
        assertEquals(1, count("SELECT COUNT(*) FROM automobile_lead"));
        assertEquals(2, count("SELECT COUNT(*) FROM automobile_consultation"));
        assertEquals(1, count("SELECT COUNT(*) FROM automobile_test_drive"));
        assertEquals("1234", jdbcTemplate.queryForObject(
                "SELECT mobile_last4 FROM automobile_lead", String.class
        ));
        assertEquals(64, jdbcTemplate.queryForObject(
                "SELECT CHAR_LENGTH(mobile_hash) FROM automobile_lead", Integer.class
        ));
        assertTrue(jdbcTemplate.queryForObject(
                "SELECT LENGTH(mobile_encrypted) FROM automobile_lead", Integer.class
        ) > 12);

        LeadDetailView detail = inquiryService.getLeadDetail(
                platformAdminId, first.leadNo()
        );
        assertEquals("13800001234", detail.contactMobile());
        assertEquals(2, detail.consultations().size());
        assertEquals(1, detail.testDrives().size());
        assertEquals("REQUESTED", detail.testDrives().get(0).status());
        assertEquals(1, inquiryService.listLeads(
                platformAdminId, "张三", "UNASSIGNED", null, 1, 20
        ).total());
    }

    @Test
    void manualAssignmentAndFollowUpAreAuditedAndRequireGacAccess() {
        BrandView brand = service.createBrand(
                gacAdminId, new BrandCommand("广汽埃安", 2, null)
        );
        ModelDetailView model = service.createModel(
                gacAdminId,
                new ModelCommand(brand.id(), "轿车", "线索车型", null, null, null, 0)
        );
        service.publishModel(gacAdminId, model.modelNo());
        var created = inquiryService.createConsultation(
                regularUserId,
                new ConsultationCommand(null, "李四", "13900005678", "咨询购车")
        );

        long secondGacAdmin = insertUser("USR-AUTO-GAC-2");
        assignRole(secondGacAdmin, "GAC_ADMIN");
        grantPlatformScope(secondGacAdmin);

        BusinessException invalidTarget = assertThrows(
                BusinessException.class,
                () -> inquiryService.assignLead(
                        gacAdminId, created.leadNo(), regularUserId, "无广汽权限"
                )
        );
        assertEquals(ErrorCode.CONFLICT, invalidTarget.errorCode());
        var assigned = inquiryService.assignLead(
                gacAdminId, created.leadNo(), secondGacAdmin, "人工分配给广汽销售"
        );
        assertEquals(secondGacAdmin, assigned.assignedUserId());
        assertEquals("ASSIGNED", assigned.assignmentStatus());

        FollowUpView followUp = inquiryService.addFollowUp(
                secondGacAdmin,
                created.leadNo(),
                "已电话联系，客户希望周六上午",
                Instant.parse("2026-12-27T02:00:00Z")
        );
        assertNotNull(followUp.followUpNo());
        assertNotNull(followUp.nextFollowUpAt());
        LeadDetailView detail = inquiryService.getLeadDetail(
                gacAdminId, created.leadNo()
        );
        assertEquals(1, detail.followUps().size());
        assertNotNull(detail.lastFollowUpAt());
        assertTrue(count("SELECT COUNT(*) FROM audit_event WHERE action_code = 'ASSIGN_LEAD'") >= 1);
        assertTrue(count("SELECT COUNT(*) FROM audit_event WHERE action_code = 'ADD_LEAD_FOLLOW_UP'") >= 1);

        BusinessException platformAssign = assertThrows(
                BusinessException.class,
                () -> inquiryService.assignLead(
                        platformAdminId, created.leadNo(), secondGacAdmin, "只读账号不可分配"
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, platformAssign.errorCode());
        BusinessException regularRead = assertThrows(
                BusinessException.class,
                () -> inquiryService.listLeads(
                        regularUserId, null, null, null, 1, 20
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, regularRead.errorCode());
    }

    @Test
    void reminderConfigDefaultsDisabledAndDoesNotAutoDispatch() {
        var initial = inquiryService.getReminderConfig(platformAdminId);
        assertFalse(initial.enabled());
        assertEquals(null, initial.unfollowedHours());
        assertFalse(initial.automaticDispatch());

        BusinessException missingHours = assertThrows(
                BusinessException.class,
                () -> inquiryService.updateReminderConfig(
                        gacAdminId, new ReminderConfigCommand(true, null)
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, missingHours.errorCode());
        BusinessException zeroHours = assertThrows(
                BusinessException.class,
                () -> inquiryService.updateReminderConfig(
                        gacAdminId, new ReminderConfigCommand(false, 0)
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, zeroHours.errorCode());
        var draft = inquiryService.updateReminderConfig(
                gacAdminId, new ReminderConfigCommand(false, 24)
        );
        assertFalse(draft.enabled());
        assertEquals(24, draft.unfollowedHours());
        assertFalse(draft.automaticDispatch());
        var configured = inquiryService.updateReminderConfig(
                gacAdminId, new ReminderConfigCommand(true, 24)
        );
        assertTrue(configured.enabled());
        assertFalse(configured.automaticDispatch());

        BusinessException platformWrite = assertThrows(
                BusinessException.class,
                () -> inquiryService.updateReminderConfig(
                        platformAdminId, new ReminderConfigCommand(false, 24)
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, platformWrite.errorCode());
    }

    @Test
    void inquiriesRequirePublishedModelsAndRemainVisibleAfterOffShelf() {
        BrandView brand = service.createBrand(
                gacAdminId, new BrandCommand("广汽传祺", 1, null)
        );
        ModelDetailView model = service.createModel(
                gacAdminId,
                new ModelCommand(brand.id(), "MPV", "上下架联动车型", null, null, null, 0)
        );
        long modelId = modelId(model.modelNo());
        BusinessException draftConsultation = assertThrows(
                BusinessException.class,
                () -> inquiryService.createConsultation(
                        regularUserId,
                        new ConsultationCommand(modelId, "王五", "13700001111", "草稿车型咨询")
                )
        );
        assertEquals(ErrorCode.CONFLICT, draftConsultation.errorCode());
        assertEquals(0, count("SELECT COUNT(*) FROM automobile_lead"));

        service.publishModel(gacAdminId, model.modelNo());
        var testDrive = inquiryService.createTestDrive(
                regularUserId,
                new TestDriveCommand(modelId, "王五", "13700001111", "工作日下午", null)
        );
        service.offShelfModel(gacAdminId, model.modelNo());
        var list = inquiryService.listTestDrives(
                platformAdminId, "王五", modelId, 1, 20
        );
        assertEquals(1, list.total());
        assertEquals(testDrive.testDriveNo(), list.items().get(0).testDriveNo());
        assertEquals("REQUESTED", list.items().get(0).status());
        assertEquals("上下架联动车型", list.items().get(0).modelName());
        BusinessException afterOffShelf = assertThrows(
                BusinessException.class,
                () -> inquiryService.createTestDrive(
                        regularUserId,
                        new TestDriveCommand(modelId, "王五", "13700001111", "下架后预约", null)
                )
        );
        assertEquals(ErrorCode.CONFLICT, afterOffShelf.errorCode());
    }

    @Test
    void campaignRulesAreVersionedAndRegistrationDoesNotClaimEligibility() {
        BrandView brand = service.createBrand(
                gacAdminId, new BrandCommand("广汽传祺", 1, null)
        );
        ModelDetailView model = service.createModel(
                gacAdminId,
                new ModelCommand(brand.id(), "SUV", "活动关联车型", null, null, null, 0)
        );
        service.publishModel(gacAdminId, model.modelNo());

        BusinessException invalidRule = assertThrows(
                BusinessException.class,
                () -> campaignService.createCampaign(
                        gacAdminId,
                        new CampaignCommand(
                                "活动规则非法",
                                null,
                                model.modelId(),
                                "[]",
                                true
                        )
                )
        );
        assertEquals(ErrorCode.BAD_REQUEST, invalidRule.errorCode());

        var draft = campaignService.createCampaign(
                gacAdminId,
                new CampaignCommand(
                        "周末试驾活动",
                        "规则由活动配置提供",
                        model.modelId(),
                        "{\"registrationNote\":\"以现场登记为准\"}",
                        false
                )
        );
        assertEquals("DRAFT", draft.status());
        assertEquals(1, draft.currentVersionNo());
        assertFalse(draft.registrationEnabled());
        BusinessException hidden = assertThrows(
                BusinessException.class,
                () -> campaignService.getPublicCampaign(draft.campaignNo())
        );
        assertEquals(ErrorCode.NOT_FOUND, hidden.errorCode());

        var updated = campaignService.updateCampaign(
                gacAdminId,
                draft.campaignNo(),
                new CampaignCommand(
                        "周末试驾活动",
                        "规则由活动配置提供",
                        model.modelId(),
                        "{\"registrationNote\":\"以现场登记为准\",\"manualReview\":true}",
                        true
                )
        );
        assertEquals(2, updated.currentVersionNo());
        assertTrue(updated.registrationEnabled());
        var published = campaignService.publishCampaign(
                gacAdminId,
                draft.campaignNo()
        );
        assertEquals("PUBLISHED", published.status());

        var registration = campaignService.register(
                regularUserId,
                draft.campaignNo(),
                new RegistrationCommand(
                        "赵六",
                        "13600004321",
                        Map.of("city", "梅州")
                )
        );
        assertEquals("SUBMITTED", registration.status());
        assertEquals(2, registration.campaignVersionNo());
        var detail = campaignService.listRegistrations(
                platformAdminId,
                draft.campaignNo(),
                1,
                20
        );
        assertEquals(1, detail.total());
        assertEquals("13600004321", detail.items().get(0).contactMobile());
        assertTrue(detail.items().get(0).ruleSnapshotJson().contains("manualReview"));
        assertTrue(detail.items().get(0).registrationDataJson().contains("梅州"));
        var registrationExport = reportExportService.export(
                gacAdminId,
                new ExportCommand(
                        "CAMPAIGN_REGISTRATIONS",
                        Instant.now().minusSeconds(60),
                        Instant.now().plusSeconds(60),
                        model.modelId()
                )
        );
        assertEquals(1, registrationExport.task().getRowCount());
        assertTrue(registrationExport.content().length > 100);
        assertTrue(count(
                "SELECT COUNT(*) FROM automobile_campaign_version WHERE campaign_id = "
                        + "(SELECT id FROM automobile_campaign WHERE campaign_no = '"
                        + draft.campaignNo() + "')"
        ) == 2);

        BusinessException platformWrite = assertThrows(
                BusinessException.class,
                () -> campaignService.offShelfCampaign(
                        platformAdminId,
                        draft.campaignNo()
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, platformWrite.errorCode());

        campaignService.offShelfCampaign(gacAdminId, draft.campaignNo());
        BusinessException closed = assertThrows(
                BusinessException.class,
                () -> campaignService.register(
                        regularUserId,
                        draft.campaignNo(),
                        new RegistrationCommand(
                                "赵六",
                                "13600004321",
                                Map.of("city", "梅州")
                        )
                )
        );
        assertEquals(ErrorCode.NOT_FOUND, closed.errorCode());
        assertEquals(1, count("SELECT COUNT(*) FROM automobile_campaign_registration"));
    }

    @Test
    void conversionMetricsAndRoleBasedExportAreTraceableAndAudited() throws Exception {
        BrandView brand = service.createBrand(
                gacAdminId, new BrandCommand("广汽埃安", 3, null)
        );
        ModelDetailView model = service.createModel(
                gacAdminId,
                new ModelCommand(brand.id(), "轿车", "统计车型", null, null, null, 0)
        );
        service.publishModel(gacAdminId, model.modelNo());
        service.getPublicModel(model.modelNo());
        service.getPublicModel(model.modelNo());
        inquiryService.createConsultation(
                regularUserId,
                new ConsultationCommand(
                        model.modelId(),
                        "统计用户",
                        "13500001234",
                        "第一次咨询"
                )
        );
        inquiryService.createConsultation(
                regularUserId,
                new ConsultationCommand(
                        model.modelId(),
                        "统计用户",
                        "13500001234",
                        "第二次咨询"
                )
        );
        inquiryService.createTestDrive(
                regularUserId,
                new TestDriveCommand(
                        model.modelId(),
                        "统计用户",
                        "13500001234",
                        "周末",
                        null
                )
        );
        Instant from = Instant.now().minusSeconds(60);
        Instant to = Instant.now().plusSeconds(60);
        var query = new ReportQuery(from, to, model.modelId());

        var report = reportService.conversionReport(platformAdminId, query);
        assertNotNull(report.metricVersion());
        assertEquals(2, report.totals().browseCount());
        assertEquals(2, report.totals().consultationCount());
        assertEquals(1, report.totals().testDriveRequestCount());
        assertEquals(new BigDecimal("1.000000"),
                report.totals().browseToConsultationRate());
        assertEquals(new BigDecimal("0.500000"),
                report.totals().browseToTestDriveRate());
        assertEquals(new BigDecimal("0.500000"),
                report.totals().consultationToTestDriveRate());
        assertEquals(1, report.items().size());
        assertEquals(model.modelId(), report.items().get(0).modelId());
        assertTrue(report.sourceTables().contains("automobile_model_view"));

        BusinessException regularRead = assertThrows(
                BusinessException.class,
                () -> reportService.conversionReport(regularUserId, query)
        );
        assertEquals(ErrorCode.FORBIDDEN, regularRead.errorCode());
        BusinessException platformExport = assertThrows(
                BusinessException.class,
                () -> reportExportService.export(
                        platformAdminId,
                        new ExportCommand("CONVERSION", from, to, model.modelId())
                )
        );
        assertEquals(ErrorCode.FORBIDDEN, platformExport.errorCode());

        var exported = reportExportService.export(
                gacAdminId,
                new ExportCommand("CONVERSION", from, to, model.modelId())
        );
        assertTrue(exported.fileName().endsWith(".xlsx"));
        assertTrue(exported.content().length > 100);
        assertEquals(1, exported.task().getRowCount());
        assertEquals(64, exported.task().getFileSha256().length());
        try (XSSFWorkbook workbook = new XSSFWorkbook(
                new ByteArrayInputStream(exported.content())
        )) {
            assertNotNull(workbook.getSheet("统计口径"));
            assertEquals(1, workbook.getSheet("车型转化").getLastRowNum());
        }
        assertTrue(count(
                "SELECT COUNT(*) FROM automobile_export_task WHERE export_no = '"
                        + exported.exportNo() + "'"
        ) == 1);
        assertTrue(count(
                "SELECT COUNT(*) FROM audit_event "
                        + "WHERE action_code = 'EXPORT_AUTOMOBILE_REPORT' "
                        + "AND object_id = '" + exported.exportNo() + "'"
        ) >= 1);
        assertEquals(
                1,
                reportExportService.export(
                        gacAdminId,
                        new ExportCommand("LEADS", from, to, null)
                ).task().getRowCount()
        );
        assertEquals(
                2,
                reportExportService.export(
                        gacAdminId,
                        new ExportCommand(
                                "CONSULTATIONS",
                                from,
                                to,
                                model.modelId()
                        )
                ).task().getRowCount()
        );
        assertEquals(
                1,
                reportExportService.export(
                        gacAdminId,
                        new ExportCommand(
                                "TEST_DRIVES",
                                from,
                                to,
                                model.modelId()
                        )
                ).task().getRowCount()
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

    private void assignRole(long userId, String roleCode) {
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT id FROM org_role WHERE role_code = ?",
                Long.class,
                roleCode
        );
        jdbcTemplate.update("""
                INSERT INTO org_user_role(user_id, role_id, granted_by, effective_from, status)
                VALUES (?, ?, ?, ?, 'ACTIVE')
                """, userId, roleId, userId, LocalDateTime.now(ZoneOffset.UTC));
    }

    private void assignReadOnlyRole(long userId) {
        jdbcTemplate.update("""
                INSERT INTO org_role(role_code, role_name, status)
                SELECT 'TEST_AUTO_READ', '测试广汽只读角色', 'ACTIVE'
                WHERE NOT EXISTS (
                    SELECT 1 FROM org_role WHERE role_code = 'TEST_AUTO_READ'
                )
                """);
        jdbcTemplate.update("""
                INSERT INTO org_role_permission(role_id, permission_id)
                SELECT role.id, permission.id
                FROM org_role role
                JOIN org_permission permission
                  ON permission.permission_code = 'automobile:read'
                WHERE role.role_code = 'TEST_AUTO_READ'
                  AND NOT EXISTS (
                      SELECT 1 FROM org_role_permission existing
                      WHERE existing.role_id = role.id
                        AND existing.permission_id = permission.id
                  )
                """);
        assignRole(userId, "TEST_AUTO_READ");
    }

    private void grantPlatformScope(long userId) {
        jdbcTemplate.update("""
                INSERT INTO org_data_scope(
                    subject_type, subject_id, scope_type, permission_code, effect, effective_from
                ) VALUES ('USER', ?, 'PLATFORM', NULL, 'ALLOW', ?)
                """, userId, LocalDateTime.now(ZoneOffset.UTC));
    }

    private String insertImageFile(long ownerUserId) {
        String fileNo = "FILAUTO" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        String sha = UUID.randomUUID().toString().replace("-", "").repeat(2);
        jdbcTemplate.update("""
                INSERT INTO file_metadata(
                    file_no, object_key, original_name, mime_type, size_bytes, sha256,
                    owner_user_id, business_type, sensitivity, scan_status, status
                ) VALUES (?, ?, 'car.png', 'image/png', 128, ?, ?, 'AUTOMOBILE_MODEL_IMAGE',
                          'INTERNAL', 'CLEAN', 'ACTIVE')
                """, fileNo, "p5/automobile/" + fileNo + ".png", sha, ownerUserId);
        return fileNo;
    }

    private int count(String sql) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class);
        return value == null ? 0 : value;
    }

    private long modelId(String modelNo) {
        Long value = jdbcTemplate.queryForObject(
                "SELECT id FROM automobile_model WHERE model_no = ?",
                Long.class,
                modelNo
        );
        return value == null ? 0 : value;
    }
}
