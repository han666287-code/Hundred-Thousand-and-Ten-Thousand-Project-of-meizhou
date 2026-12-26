package com.yunshangdongshi.automobile.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.automobile.domain.AutomobileCampaignRecord;
import com.yunshangdongshi.automobile.domain.AutomobileCampaignRegistrationRecord;
import com.yunshangdongshi.automobile.domain.AutomobileCampaignVersionRecord;
import com.yunshangdongshi.automobile.domain.AutomobileModelRecord;
import com.yunshangdongshi.automobile.persistence.AutomobileCampaignMapper;
import com.yunshangdongshi.automobile.persistence.AutomobileModelMapper;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.IdentityProfileService;
import com.yunshangdongshi.identity.application.PhoneCryptoService;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class AutomobileCampaignService {
    private static final String READ_PERMISSION = AutomobileCatalogService.READ_PERMISSION;
    private static final String MANAGE_PERMISSION = AutomobileCatalogService.MANAGE_PERMISSION;
    private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final List<String> CAMPAIGN_STATUSES = List.of(
            "DRAFT", "PUBLISHED", "OFF_SHELF"
    );

    private final AutomobileCampaignMapper mapper;
    private final AutomobileModelMapper modelMapper;
    private final IdentityProfileService identityProfileService;
    private final PhoneCryptoService phoneCrypto;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public AutomobileCampaignService(
            AutomobileCampaignMapper mapper,
            AutomobileModelMapper modelMapper,
            IdentityProfileService identityProfileService,
            PhoneCryptoService phoneCrypto,
            PermissionService permissionService,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.mapper = mapper;
        this.modelMapper = modelMapper;
        this.identityProfileService = identityProfileService;
        this.phoneCrypto = phoneCrypto;
        this.permissionService = permissionService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public PageResult<CampaignView> listPublicCampaigns(
            String keyword,
            Long modelId,
            int page,
            int pageSize
    ) {
        String normalizedKeyword = optionalText(keyword, 100);
        Long normalizedModelId = positiveIdOrNull(modelId, "车型编号不合法");
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countPublic(normalizedKeyword, normalizedModelId);
        List<CampaignView> items = mapper.selectPublic(
                normalizedKeyword,
                normalizedModelId,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toCampaignView).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public CampaignView getPublicCampaign(String campaignNo) {
        AutomobileCampaignRecord campaign = requirePublished(campaignNo);
        return toCampaignView(campaign);
    }

    @Transactional
    public RegistrationCreatedView register(
            long userId,
            String campaignNo,
            RegistrationCommand command
    ) {
        requireActiveUser(userId);
        AutomobileCampaignRecord campaign = requirePublished(campaignNo);
        if (!campaign.isRegistrationEnabled()) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "当前活动未开放报名"
            );
        }
        Contact contact = contact(
                command.contactName(),
                command.contactMobile()
        );
        String registrationDataJson = registrationDataJson(
                command.registrationData()
        );
        AutomobileCampaignRegistrationRecord record =
                new AutomobileCampaignRegistrationRecord();
        record.setRegistrationNo("CAR-" + UUID.randomUUID());
        record.setCampaignId(campaign.getId());
        record.setCampaignVersionId(campaign.getCurrentVersionId());
        record.setCampaignVersionNo(campaign.getCurrentVersionNo());
        record.setUserId(userId);
        record.setModelId(campaign.getModelId());
        record.setCampaignTitleSnapshot(campaign.getTitle());
        record.setModelNameSnapshot(campaign.getModelName());
        record.setContactName(contact.name());
        record.setMobileEncrypted(contact.encrypted());
        record.setMobileHash(contact.hash());
        record.setMobileLast4(contact.last4());
        record.setRuleSnapshotJson(campaign.getRuleJson());
        record.setRegistrationDataJson(registrationDataJson);
        record.setStatus("SUBMITTED");
        LocalDateTime createdAt = LocalDateTime.now(ZoneOffset.UTC);
        record.setCreatedAt(createdAt);
        mapper.insertRegistration(record);
        audit(
                userId,
                "CREATE_CAMPAIGN_REGISTRATION",
                "AUTOMOBILE_CAMPAIGN_REGISTRATION",
                record.getRegistrationNo(),
                campaign.getCampaignNo() + ";version=" + campaign.getCurrentVersionNo()
        );
        return new RegistrationCreatedView(
                record.getRegistrationNo(),
                campaign.getCampaignNo(),
                record.getCampaignVersionNo(),
                "SUBMITTED",
                createdAt
        );
    }

    public PageResult<CampaignView> listAdminCampaigns(
            long operatorUserId,
            String keyword,
            String status,
            Long modelId,
            int page,
            int pageSize
    ) {
        requireRead(operatorUserId);
        String normalizedKeyword = optionalText(keyword, 100);
        String normalizedStatus = normalizeStatus(status);
        Long normalizedModelId = positiveIdOrNull(modelId, "车型编号不合法");
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countAdmin(
                normalizedKeyword,
                normalizedStatus,
                normalizedModelId
        );
        List<CampaignView> items = mapper.selectAdmin(
                normalizedKeyword,
                normalizedStatus,
                normalizedModelId,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toCampaignView).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public CampaignView getAdminCampaign(long operatorUserId, String campaignNo) {
        requireRead(operatorUserId);
        return toCampaignView(requireCampaign(campaignNo));
    }

    @Transactional
    public CampaignView createCampaign(
            long operatorUserId,
            CampaignCommand command
    ) {
        requireManage(operatorUserId);
        ValidatedCampaign validated = validateCampaign(command);
        AutomobileCampaignRecord campaign = new AutomobileCampaignRecord();
        campaign.setCampaignNo("CAM-" + UUID.randomUUID());
        campaign.setTitle(validated.title());
        campaign.setSummary(validated.summary());
        campaign.setModelId(validated.modelId());
        campaign.setCreatedBy(operatorUserId);
        campaign.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        mapper.insertCampaign(campaign);
        insertVersion(operatorUserId, campaign.getId(), 1, validated);
        audit(
                operatorUserId,
                "CREATE_CAMPAIGN",
                "AUTOMOBILE_CAMPAIGN",
                campaign.getCampaignNo(),
                validated.title() + ";version=1"
        );
        return toCampaignView(mapper.selectByNo(campaign.getCampaignNo()));
    }

    @Transactional
    public CampaignView updateCampaign(
            long operatorUserId,
            String campaignNo,
            CampaignCommand command
    ) {
        requireManage(operatorUserId);
        AutomobileCampaignRecord existing = requireCampaign(campaignNo);
        if (!"DRAFT".equals(existing.getStatus())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "只有草稿活动可以更新规则"
            );
        }
        ValidatedCampaign validated = validateCampaign(command);
        int nextVersion = existing.getCurrentVersionNo() + 1;
        mapper.updateDraft(
                existing.getId(),
                validated.title(),
                validated.summary(),
                validated.modelId()
        );
        insertVersion(
                operatorUserId,
                existing.getId(),
                nextVersion,
                validated
        );
        audit(
                operatorUserId,
                "UPDATE_CAMPAIGN_VERSION",
                "AUTOMOBILE_CAMPAIGN",
                existing.getCampaignNo(),
                "version=" + nextVersion
        );
        return toCampaignView(mapper.selectByNo(existing.getCampaignNo()));
    }

    @Transactional
    public CampaignView publishCampaign(long operatorUserId, String campaignNo) {
        requireManage(operatorUserId);
        AutomobileCampaignRecord campaign = requireCampaign(campaignNo);
        if ("PUBLISHED".equals(campaign.getStatus())) {
            return toCampaignView(campaign);
        }
        mapper.markPublished(campaign.getId(), LocalDateTime.now(ZoneOffset.UTC));
        audit(
                operatorUserId,
                "PUBLISH_CAMPAIGN",
                "AUTOMOBILE_CAMPAIGN",
                campaign.getCampaignNo(),
                "version=" + campaign.getCurrentVersionNo()
        );
        return toCampaignView(mapper.selectByNo(campaign.getCampaignNo()));
    }

    @Transactional
    public CampaignView offShelfCampaign(long operatorUserId, String campaignNo) {
        requireManage(operatorUserId);
        AutomobileCampaignRecord campaign = requireCampaign(campaignNo);
        if (!"PUBLISHED".equals(campaign.getStatus())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "当前活动不是已发布状态"
            );
        }
        mapper.markOffShelf(campaign.getId(), LocalDateTime.now(ZoneOffset.UTC));
        audit(
                operatorUserId,
                "OFF_SHELF_CAMPAIGN",
                "AUTOMOBILE_CAMPAIGN",
                campaign.getCampaignNo(),
                "保留全部报名及规则版本"
        );
        return toCampaignView(mapper.selectByNo(campaign.getCampaignNo()));
    }

    public PageResult<RegistrationView> listRegistrations(
            long operatorUserId,
            String campaignNo,
            int page,
            int pageSize
    ) {
        requireRead(operatorUserId);
        AutomobileCampaignRecord campaign = requireCampaign(campaignNo);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countRegistrations(campaign.getId());
        List<RegistrationView> items = mapper.selectRegistrations(
                campaign.getId(),
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toRegistrationView).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    private void insertVersion(
            long operatorUserId,
            long campaignId,
            int versionNo,
            ValidatedCampaign campaign
    ) {
        AutomobileCampaignVersionRecord version =
                new AutomobileCampaignVersionRecord();
        version.setCampaignId(campaignId);
        version.setVersionNo(versionNo);
        version.setRuleJson(campaign.ruleJson());
        version.setRegistrationEnabled(campaign.registrationEnabled());
        version.setCreatedBy(operatorUserId);
        version.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        mapper.insertVersion(version);
        mapper.setCurrentVersion(campaignId, version.getId());
    }

    private ValidatedCampaign validateCampaign(CampaignCommand command) {
        if (command == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "活动配置不能为空");
        }
        String title = requiredText(command.title(), "活动标题", 200);
        String summary = optionalText(command.summary(), 500);
        Long modelId = positiveIdOrNull(command.modelId(), "车型编号不合法");
        AutomobileModelRecord model = modelId == null
                ? null : modelMapper.selectById(modelId);
        if (modelId != null && model == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String ruleJson = validateRuleJson(command.ruleJson());
        return new ValidatedCampaign(
                title,
                summary,
                model == null ? null : model.getId(),
                ruleJson,
                Boolean.TRUE.equals(command.registrationEnabled())
        );
    }

    private String validateRuleJson(String value) {
        String normalized = requiredText(value, "活动规则", 65536);
        try {
            Object parsed = objectMapper.readValue(normalized, Object.class);
            if (!(parsed instanceof Map<?, ?>)) {
                throw new IllegalArgumentException("not object");
            }
            return normalized;
        } catch (RuntimeException exception) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "活动规则必须为 JSON 对象"
            );
        }
    }

    private String registrationDataJson(Object value) {
        if (value != null && !(value instanceof Map<?, ?>)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "报名数据必须为 JSON 对象"
            );
        }
        String serialized;
        try {
            serialized = objectMapper.writeValueAsString(
                    value == null ? Map.of() : value
            );
        } catch (RuntimeException exception) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "报名数据必须为合法 JSON 对象"
            );
        }
        if (serialized.length() > 65536) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "报名数据过长"
            );
        }
        return serialized;
    }

    private AutomobileCampaignRecord requirePublished(String campaignNo) {
        AutomobileCampaignRecord campaign = mapper.selectByNo(
                requiredText(campaignNo, "活动编号", 64)
        );
        if (campaign == null || !"PUBLISHED".equals(campaign.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return campaign;
    }

    private AutomobileCampaignRecord requireCampaign(String campaignNo) {
        AutomobileCampaignRecord campaign = mapper.selectByNo(
                requiredText(campaignNo, "活动编号", 64)
        );
        if (campaign == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return campaign;
    }

    private Contact contact(String name, String mobile) {
        String normalizedName = requiredText(name, "联系人姓名", 100);
        if (mobile == null || !MOBILE.matcher(mobile.trim()).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "联系人手机号格式不正确");
        }
        String normalizedMobile = mobile.trim();
        return new Contact(
                normalizedName,
                phoneCrypto.encrypt(normalizedMobile),
                phoneCrypto.hash(normalizedMobile),
                normalizedMobile.substring(normalizedMobile.length() - 4)
        );
    }

    private void requireActiveUser(long userId) {
        IdentityUser user = identityProfileService.currentUser(userId);
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private void requireRead(long userId) {
        permissionService.requireAccess(
                userId, READ_PERMISSION, null, null, null
        );
    }

    private void requireManage(long userId) {
        permissionService.requireAccess(
                userId, MANAGE_PERMISSION, null, null, null
        );
    }

    private CampaignView toCampaignView(AutomobileCampaignRecord campaign) {
        return new CampaignView(
                campaign.getCampaignNo(),
                campaign.getTitle(),
                campaign.getSummary(),
                campaign.getModelId(),
                campaign.getModelName(),
                campaign.getStatus(),
                campaign.getCurrentVersionNo(),
                campaign.getRuleJson(),
                campaign.isRegistrationEnabled(),
                campaign.getPublishedAt(),
                campaign.getOffShelfAt(),
                campaign.getCreatedAt(),
                campaign.getUpdatedAt()
        );
    }

    private RegistrationView toRegistrationView(
            AutomobileCampaignRegistrationRecord registration
    ) {
        return new RegistrationView(
                registration.getRegistrationNo(),
                registration.getCampaignNo(),
                registration.getCampaignVersionNo(),
                registration.getUserId(),
                registration.getModelId(),
                registration.getCampaignTitleSnapshot(),
                registration.getModelNameSnapshot(),
                registration.getContactName(),
                phoneCrypto.decrypt(registration.getMobileEncrypted()),
                registration.getMobileLast4(),
                registration.getRuleSnapshotJson(),
                registration.getRegistrationDataJson(),
                registration.getStatus(),
                registration.getCreatedAt()
        );
    }

    private String normalizeStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (!CAMPAIGN_STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "活动状态不合法");
        }
        return normalized;
    }

    private Long positiveIdOrNull(Long id, String message) {
        if (id == null) {
            return null;
        }
        if (id <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return id;
    }

    private String requiredText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "不能为空");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, fieldName + "过长");
        }
        return normalized;
    }

    private String optionalText(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文本长度超过限制");
        }
        return normalized;
    }

    private void audit(
            long operatorUserId,
            String actionCode,
            String objectType,
            String objectId,
            String reason
    ) {
        auditService.record(
                operatorUserId,
                null,
                null,
                "AUTOMOBILE",
                actionCode,
                objectType,
                objectId,
                "SUCCESS",
                reason
        );
    }

    private record Contact(
            String name,
            byte[] encrypted,
            String hash,
            String last4
    ) {
    }

    private record ValidatedCampaign(
            String title,
            String summary,
            Long modelId,
            String ruleJson,
            boolean registrationEnabled
    ) {
    }

    public record CampaignCommand(
            String title,
            String summary,
            Long modelId,
            String ruleJson,
            Boolean registrationEnabled
    ) {
    }

    public record RegistrationCommand(
            String contactName,
            String contactMobile,
            Map<String, Object> registrationData
    ) {
    }

    public record CampaignView(
            String campaignNo,
            String title,
            String summary,
            Long modelId,
            String modelName,
            String status,
            int currentVersionNo,
            String ruleJson,
            boolean registrationEnabled,
            LocalDateTime publishedAt,
            LocalDateTime offShelfAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record RegistrationCreatedView(
            String registrationNo,
            String campaignNo,
            int campaignVersionNo,
            String status,
            LocalDateTime createdAt
    ) {
    }

    public record RegistrationView(
            String registrationNo,
            String campaignNo,
            int campaignVersionNo,
            Long userId,
            Long modelId,
            String campaignTitle,
            String modelName,
            String contactName,
            String contactMobile,
            String mobileLast4,
            String ruleSnapshotJson,
            String registrationDataJson,
            String status,
            LocalDateTime createdAt
    ) {
    }

    public record PageResult<T>(
            long total,
            int page,
            int pageSize,
            List<T> items
    ) {
    }
}
