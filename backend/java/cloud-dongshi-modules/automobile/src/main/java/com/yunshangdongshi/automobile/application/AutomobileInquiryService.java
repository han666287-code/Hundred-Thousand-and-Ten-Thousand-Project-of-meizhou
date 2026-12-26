package com.yunshangdongshi.automobile.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.automobile.domain.AutomobileConsultationRecord;
import com.yunshangdongshi.automobile.domain.AutomobileFollowUpRecord;
import com.yunshangdongshi.automobile.domain.AutomobileLeadRecord;
import com.yunshangdongshi.automobile.domain.AutomobileModelRecord;
import com.yunshangdongshi.automobile.domain.AutomobileReminderConfigRecord;
import com.yunshangdongshi.automobile.domain.AutomobileTestDriveRecord;
import com.yunshangdongshi.automobile.persistence.AutomobileInquiryMapper;
import com.yunshangdongshi.automobile.persistence.AutomobileModelMapper;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.IdentityProfileService;
import com.yunshangdongshi.identity.application.PhoneCryptoService;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class AutomobileInquiryService {
    public static final String READ_PERMISSION = AutomobileCatalogService.READ_PERMISSION;
    public static final String MANAGE_PERMISSION = AutomobileCatalogService.MANAGE_PERMISSION;
    private static final String REMINDER_CONFIG_CODE = "GAC_LEAD_FOLLOW_UP";
    private static final String GAC_ACCESS_PERMISSION = "gac:access";
    private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");

    private final AutomobileInquiryMapper mapper;
    private final AutomobileModelMapper modelMapper;
    private final IdentityProfileService identityProfileService;
    private final PhoneCryptoService phoneCrypto;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public AutomobileInquiryService(
            AutomobileInquiryMapper mapper,
            AutomobileModelMapper modelMapper,
            IdentityProfileService identityProfileService,
            PhoneCryptoService phoneCrypto,
            PermissionService permissionService,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.modelMapper = modelMapper;
        this.identityProfileService = identityProfileService;
        this.phoneCrypto = phoneCrypto;
        this.permissionService = permissionService;
        this.auditService = auditService;
    }

    @Transactional
    public ConsultationCreatedView createConsultation(
            long userId,
            ConsultationCommand command
    ) {
        requireActiveUser(userId);
        Contact contact = contact(command.contactName(), command.contactMobile());
        String content = requiredText(command.content(), "咨询内容", 2000);
        AutomobileModelRecord model = command.modelId() == null
                ? null : requirePublicModel(command.modelId());
        AutomobileLeadRecord lead = mergeLead(userId, contact);
        AutomobileConsultationRecord record = new AutomobileConsultationRecord();
        record.setConsultationNo("CON-" + UUID.randomUUID());
        record.setLeadId(lead.getId());
        record.setUserId(userId);
        record.setModelId(model == null ? null : model.getId());
        record.setModelNameSnapshot(model == null ? null : model.getModelName());
        record.setBrandNameSnapshot(model == null ? null : model.getBrandName());
        record.setContactName(contact.name());
        record.setMobileEncrypted(contact.encrypted());
        record.setMobileHash(contact.hash());
        record.setMobileLast4(contact.last4());
        record.setContent(content);
        LocalDateTime createdAt = LocalDateTime.now(ZoneOffset.UTC);
        record.setCreatedAt(createdAt);
        mapper.insertConsultation(record);
        audit(
                userId, "CREATE_CONSULTATION", "AUTOMOBILE_CONSULTATION",
                record.getConsultationNo(), lead.getLeadNo()
        );
        return new ConsultationCreatedView(
                record.getConsultationNo(),
                lead.getLeadNo(),
                record.getModelId(),
                record.getBrandNameSnapshot(),
                record.getModelNameSnapshot(),
                createdAt
        );
    }

    @Transactional
    public TestDriveCreatedView createTestDrive(
            long userId,
            TestDriveCommand command
    ) {
        requireActiveUser(userId);
        Contact contact = contact(command.contactName(), command.contactMobile());
        AutomobileModelRecord model = requirePublicModel(command.modelId());
        String preferredTimeSlot = requiredText(
                command.preferredTimeSlot(), "意向时间段", 200
        );
        String note = optionalText(command.note(), 500);
        AutomobileLeadRecord lead = mergeLead(userId, contact);
        AutomobileTestDriveRecord record = new AutomobileTestDriveRecord();
        record.setTestDriveNo("TDR-" + UUID.randomUUID());
        record.setLeadId(lead.getId());
        record.setUserId(userId);
        record.setModelId(model.getId());
        record.setModelNameSnapshot(model.getModelName());
        record.setBrandNameSnapshot(model.getBrandName());
        record.setContactName(contact.name());
        record.setMobileEncrypted(contact.encrypted());
        record.setMobileHash(contact.hash());
        record.setMobileLast4(contact.last4());
        record.setPreferredTimeSlot(preferredTimeSlot);
        record.setNote(note);
        record.setStatus("REQUESTED");
        LocalDateTime createdAt = LocalDateTime.now(ZoneOffset.UTC);
        record.setCreatedAt(createdAt);
        mapper.insertTestDrive(record);
        audit(
                userId, "CREATE_TEST_DRIVE_INTENT", "AUTOMOBILE_TEST_DRIVE",
                record.getTestDriveNo(), lead.getLeadNo()
        );
        return new TestDriveCreatedView(
                record.getTestDriveNo(),
                lead.getLeadNo(),
                record.getModelId(),
                record.getBrandNameSnapshot(),
                record.getModelNameSnapshot(),
                record.getPreferredTimeSlot(),
                "REQUESTED",
                createdAt
        );
    }

    public PageResult<LeadSummaryView> listLeads(
            long operatorUserId,
            String keyword,
            String assignmentStatus,
            Long assignedUserId,
            int page,
            int pageSize
    ) {
        requireRead(operatorUserId);
        String normalizedKeyword = optionalText(keyword, 100);
        String normalizedAssignment = normalizeAssignmentStatus(assignmentStatus);
        Long normalizedAssigned = positiveIdOrNull(assignedUserId, "分配用户编号不合法");
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countAdmin(
                normalizedKeyword, normalizedAssignment, normalizedAssigned
        );
        List<LeadSummaryView> items = mapper.selectAdmin(
                normalizedKeyword,
                normalizedAssignment,
                normalizedAssigned,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toLeadSummary).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public LeadDetailView getLeadDetail(long operatorUserId, String leadNo) {
        requireRead(operatorUserId);
        AutomobileLeadRecord lead = requireLead(leadNo);
        audit(
                operatorUserId, "VIEW_LEAD_DETAIL", "AUTOMOBILE_LEAD",
                lead.getLeadNo(), "查看线索及联系信息"
        );
        String contactMobile = phoneCrypto.decrypt(lead.getMobileEncrypted());
        return new LeadDetailView(
                lead.getLeadNo(),
                lead.getUserId(),
                lead.getContactName(),
                contactMobile,
                lead.getMobileLast4(),
                lead.getAssignedUserId(),
                lead.getAssignedBy(),
                lead.getAssignedAt(),
                lead.getLastFollowUpAt(),
                lead.getCreatedAt(),
                lead.getUpdatedAt(),
                lead.getConsultationCount(),
                lead.getTestDriveCount(),
                mapper.listConsultationsByLead(lead.getId()).stream()
                        .map(this::toConsultationAdminView)
                        .toList(),
                mapper.listTestDrivesByLead(lead.getId()).stream()
                        .map(this::toTestDriveAdminView)
                        .toList(),
                mapper.listFollowUps(lead.getId()).stream()
                        .map(this::toFollowUpView)
                        .toList()
        );
    }

    @Transactional
    public LeadSummaryView assignLead(
            long operatorUserId,
            String leadNo,
            long assignedUserId,
            String reason
    ) {
        requireManage(operatorUserId);
        AutomobileLeadRecord lead = requireLead(leadNo);
        String normalizedReason = requiredText(reason, "分配原因", 500);
        if (assignedUserId <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "被分配用户编号不合法");
        }
        IdentityUser target = identityProfileService.currentUser(assignedUserId);
        if (!"ACTIVE".equals(target.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "被分配用户账号不可用");
        }
        if (!permissionService.permissionCodes(assignedUserId)
                .contains(GAC_ACCESS_PERMISSION)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "被分配用户没有广汽工作台访问权限"
            );
        }
        Long previous = lead.getAssignedUserId();
        mapper.assignLead(
                lead.getId(),
                assignedUserId,
                operatorUserId,
                LocalDateTime.now(ZoneOffset.UTC)
        );
        String auditReason = normalizedReason
                + ";assignedUserId=" + assignedUserId
                + (previous == null ? "" : ";previous=" + previous);
        audit(
                operatorUserId, "ASSIGN_LEAD", "AUTOMOBILE_LEAD",
                lead.getLeadNo(), auditReason
        );
        return toLeadSummary(mapper.selectLeadByNo(lead.getLeadNo()));
    }

    @Transactional
    public FollowUpView addFollowUp(
            long operatorUserId,
            String leadNo,
            String content,
            Instant nextFollowUpAt
    ) {
        requireManage(operatorUserId);
        AutomobileLeadRecord lead = requireLead(leadNo);
        String normalizedContent = requiredText(content, "跟进内容", 1000);
        LocalDateTime followedAt = LocalDateTime.now(ZoneOffset.UTC);
        AutomobileFollowUpRecord record = new AutomobileFollowUpRecord();
        record.setFollowUpNo("LFU-" + UUID.randomUUID());
        record.setLeadId(lead.getId());
        record.setOperatorUserId(operatorUserId);
        record.setContent(normalizedContent);
        record.setNextFollowUpAt(nextFollowUpAt == null
                ? null : LocalDateTime.ofInstant(nextFollowUpAt, ZoneOffset.UTC));
        record.setCreatedAt(followedAt);
        mapper.insertFollowUp(record);
        mapper.touchFollowUp(lead.getId(), followedAt);
        audit(
                operatorUserId, "ADD_LEAD_FOLLOW_UP", "AUTOMOBILE_LEAD",
                lead.getLeadNo(), record.getFollowUpNo()
        );
        return new FollowUpView(
                record.getFollowUpNo(),
                record.getOperatorUserId(),
                record.getContent(),
                record.getNextFollowUpAt(),
                followedAt
        );
    }

    public PageResult<ConsultationAdminView> listConsultations(
            long operatorUserId,
            String keyword,
            Long modelId,
            int page,
            int pageSize
    ) {
        requireRead(operatorUserId);
        String normalizedKeyword = optionalText(keyword, 100);
        Long normalizedModelId = positiveIdOrNull(modelId, "车型编号不合法");
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countConsultationsAdmin(normalizedKeyword, normalizedModelId);
        List<ConsultationAdminView> items = mapper.selectConsultationsAdmin(
                normalizedKeyword,
                normalizedModelId,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toConsultationAdminView).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public PageResult<TestDriveAdminView> listTestDrives(
            long operatorUserId,
            String keyword,
            Long modelId,
            int page,
            int pageSize
    ) {
        requireRead(operatorUserId);
        String normalizedKeyword = optionalText(keyword, 100);
        Long normalizedModelId = positiveIdOrNull(modelId, "车型编号不合法");
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countTestDrivesAdmin(normalizedKeyword, normalizedModelId);
        List<TestDriveAdminView> items = mapper.selectTestDrivesAdmin(
                normalizedKeyword,
                normalizedModelId,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toTestDriveAdminView).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public ReminderConfigView getReminderConfig(long operatorUserId) {
        requireRead(operatorUserId);
        return toReminderView(requireReminderConfig());
    }

    @Transactional
    public ReminderConfigView updateReminderConfig(
            long operatorUserId,
            ReminderConfigCommand command
    ) {
        requireManage(operatorUserId);
        if (command == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "提醒配置不能为空");
        }
        if (command.unfollowedHours() != null && command.unfollowedHours() <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "未跟进提醒小时数必须为正整数");
        }
        if (command.enabled() && command.unfollowedHours() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "启用提醒前必须配置未跟进小时数");
        }
        mapper.updateReminderConfig(
                REMINDER_CONFIG_CODE,
                command.enabled(),
                command.unfollowedHours(),
                operatorUserId
        );
        audit(
                operatorUserId,
                "UPDATE_REMINDER_CONFIG",
                "AUTOMOBILE_REMINDER_CONFIG",
                REMINDER_CONFIG_CODE,
                "enabled=" + command.enabled()
                        + ";hours=" + command.unfollowedHours()
        );
        return toReminderView(requireReminderConfig());
    }

    private AutomobileLeadRecord mergeLead(long userId, Contact contact) {
        AutomobileLeadRecord existing = mapper.selectLeadByUserId(userId);
        if (existing == null) {
            AutomobileLeadRecord lead = new AutomobileLeadRecord();
            lead.setLeadNo("ALD-" + UUID.randomUUID());
            lead.setUserId(userId);
            lead.setContactName(contact.name());
            lead.setMobileEncrypted(contact.encrypted());
            lead.setMobileHash(contact.hash());
            lead.setMobileLast4(contact.last4());
            lead.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
            mapper.insertLead(lead);
            return lead;
        }
        mapper.updateLeadContact(
                existing.getId(),
                contact.name(),
                contact.encrypted(),
                contact.hash(),
                contact.last4()
        );
        existing.setContactName(contact.name());
        existing.setMobileEncrypted(contact.encrypted());
        existing.setMobileHash(contact.hash());
        existing.setMobileLast4(contact.last4());
        return existing;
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

    private AutomobileModelRecord requirePublicModel(Long modelId) {
        if (modelId == null || modelId <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "车型编号不能为空");
        }
        AutomobileModelRecord model = modelMapper.selectById(modelId);
        if (model == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"ON_SHELF".equals(model.getStatus())
                || !"ACTIVE".equals(model.getBrandStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "车型当前未上架，不能提交咨询或试驾");
        }
        return model;
    }

    private AutomobileLeadRecord requireLead(String leadNo) {
        AutomobileLeadRecord lead = mapper.selectLeadByNo(
                requiredText(leadNo, "线索编号", 64)
        );
        if (lead == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return lead;
    }

    private AutomobileReminderConfigRecord requireReminderConfig() {
        AutomobileReminderConfigRecord config =
                mapper.selectReminderConfig(REMINDER_CONFIG_CODE);
        if (config == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "提醒配置尚未初始化");
        }
        return config;
    }

    private LeadSummaryView toLeadSummary(AutomobileLeadRecord lead) {
        return new LeadSummaryView(
                lead.getLeadNo(),
                lead.getUserId(),
                lead.getContactName(),
                lead.getMobileLast4(),
                lead.getAssignedUserId(),
                lead.getAssignedUserId() == null ? "UNASSIGNED" : "ASSIGNED",
                lead.getAssignedAt(),
                lead.getLastFollowUpAt(),
                lead.getConsultationCount(),
                lead.getTestDriveCount(),
                lead.getCreatedAt(),
                lead.getUpdatedAt()
        );
    }

    private ConsultationAdminView toConsultationAdminView(
            AutomobileConsultationRecord record
    ) {
        return new ConsultationAdminView(
                record.getConsultationNo(),
                record.getLeadNo(),
                record.getUserId(),
                record.getModelId(),
                record.getBrandNameSnapshot(),
                record.getModelNameSnapshot(),
                record.getContactName(),
                phoneCrypto.decrypt(record.getMobileEncrypted()),
                record.getMobileLast4(),
                record.getContent(),
                record.getCreatedAt()
        );
    }

    private TestDriveAdminView toTestDriveAdminView(AutomobileTestDriveRecord record) {
        return new TestDriveAdminView(
                record.getTestDriveNo(),
                record.getLeadNo(),
                record.getUserId(),
                record.getModelId(),
                record.getBrandNameSnapshot(),
                record.getModelNameSnapshot(),
                record.getContactName(),
                phoneCrypto.decrypt(record.getMobileEncrypted()),
                record.getMobileLast4(),
                record.getPreferredTimeSlot(),
                record.getNote(),
                record.getStatus(),
                record.getCreatedAt()
        );
    }

    private FollowUpView toFollowUpView(AutomobileFollowUpRecord record) {
        return new FollowUpView(
                record.getFollowUpNo(),
                record.getOperatorUserId(),
                record.getContent(),
                record.getNextFollowUpAt(),
                record.getCreatedAt()
        );
    }

    private ReminderConfigView toReminderView(AutomobileReminderConfigRecord config) {
        return new ReminderConfigView(
                config.getConfigCode(),
                config.isEnabled(),
                config.getUnfollowedHours(),
                false,
                config.getUpdatedBy(),
                config.getUpdatedAt()
        );
    }

    private String normalizeAssignmentStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (!List.of("UNASSIGNED", "ASSIGNED").contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "线索分配状态不合法");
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
                operatorUserId, null, null, "AUTOMOBILE",
                actionCode, objectType, objectId, "SUCCESS", reason
        );
    }

    private record Contact(
            String name,
            byte[] encrypted,
            String hash,
            String last4
    ) {
    }

    public record ConsultationCommand(
            Long modelId,
            String contactName,
            String contactMobile,
            String content
    ) {
    }

    public record TestDriveCommand(
            Long modelId,
            String contactName,
            String contactMobile,
            String preferredTimeSlot,
            String note
    ) {
    }

    public record ReminderConfigCommand(boolean enabled, Integer unfollowedHours) {
    }

    public record ConsultationCreatedView(
            String consultationNo,
            String leadNo,
            Long modelId,
            String brandName,
            String modelName,
            LocalDateTime createdAt
    ) {
    }

    public record TestDriveCreatedView(
            String testDriveNo,
            String leadNo,
            Long modelId,
            String brandName,
            String modelName,
            String preferredTimeSlot,
            String status,
            LocalDateTime createdAt
    ) {
    }

    public record LeadSummaryView(
            String leadNo,
            Long userId,
            String contactName,
            String mobileLast4,
            Long assignedUserId,
            String assignmentStatus,
            LocalDateTime assignedAt,
            LocalDateTime lastFollowUpAt,
            int consultationCount,
            int testDriveCount,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record LeadDetailView(
            String leadNo,
            Long userId,
            String contactName,
            String contactMobile,
            String mobileLast4,
            Long assignedUserId,
            Long assignedBy,
            LocalDateTime assignedAt,
            LocalDateTime lastFollowUpAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            int consultationCount,
            int testDriveCount,
            List<ConsultationAdminView> consultations,
            List<TestDriveAdminView> testDrives,
            List<FollowUpView> followUps
    ) {
    }

    public record ConsultationAdminView(
            String consultationNo,
            String leadNo,
            Long userId,
            Long modelId,
            String brandName,
            String modelName,
            String contactName,
            String contactMobile,
            String mobileLast4,
            String content,
            LocalDateTime createdAt
    ) {
    }

    public record TestDriveAdminView(
            String testDriveNo,
            String leadNo,
            Long userId,
            Long modelId,
            String brandName,
            String modelName,
            String contactName,
            String contactMobile,
            String mobileLast4,
            String preferredTimeSlot,
            String note,
            String status,
            LocalDateTime createdAt
    ) {
    }

    public record FollowUpView(
            String followUpNo,
            Long operatorUserId,
            String content,
            LocalDateTime nextFollowUpAt,
            LocalDateTime createdAt
    ) {
    }

    public record ReminderConfigView(
            String configCode,
            boolean enabled,
            Integer unfollowedHours,
            boolean automaticDispatch,
            Long updatedBy,
            LocalDateTime updatedAt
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
