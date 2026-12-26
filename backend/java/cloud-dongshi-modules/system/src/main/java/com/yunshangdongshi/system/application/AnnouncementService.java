package com.yunshangdongshi.system.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.domain.AnnouncementRecord;
import com.yunshangdongshi.system.persistence.AnnouncementMapper;
import com.yunshangdongshi.village.application.VillageOperationalAccessService;
import com.yunshangdongshi.village.domain.VillageRecord;
import com.yunshangdongshi.village.persistence.VillageMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class AnnouncementService {
    public static final String READ_PERMISSION = "announcement:read";
    public static final String PUBLISHER_PLATFORM =
            "announcement:publisher:platform";
    public static final String PUBLISHER_VILLAGE =
            "announcement:publisher:village";
    public static final String PUBLISHER_AUTOMOBILE =
            "announcement:publisher:automobile";
    public static final String SUPERVISE_PERMISSION =
            "announcement:supervise";

    private static final Set<String> PUBLISHERS = Set.of(
            "PLATFORM", "VILLAGE", "AUTOMOBILE"
    );
    private static final Set<String> TARGET_SCOPES = Set.of(
            "PLATFORM", "VILLAGE", "AUTOMOBILE"
    );
    private static final Set<String> SCENES = Set.of(
            "GENERAL", "AUTOMOBILE"
    );
    private static final Set<String> STATUSES = Set.of(
            "DRAFT", "PUBLISHED", "OFF_SHELF"
    );

    private final AnnouncementMapper mapper;
    private final PermissionService permissionService;
    private final VillageOperationalAccessService villageAccessService;
    private final VillageMapper villageMapper;
    private final AuditService auditService;

    public AnnouncementService(
            AnnouncementMapper mapper,
            PermissionService permissionService,
            VillageOperationalAccessService villageAccessService,
            VillageMapper villageMapper,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.villageAccessService = villageAccessService;
        this.villageMapper = villageMapper;
        this.auditService = auditService;
    }

    public PageResult<PublicAnnouncementView> listPublic(
            String scene,
            Long villageId,
            int page,
            int pageSize
    ) {
        String normalizedScene = normalizeScene(scene);
        Long normalizedVillageId = positiveIdOrNull(
                villageId,
                "村庄编号不合法"
        );
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countPublic(normalizedScene, normalizedVillageId);
        List<PublicAnnouncementView> items = mapper.selectPublic(
                normalizedScene,
                normalizedVillageId,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toPublicView).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public PublicAnnouncementView getPublic(
            String announcementNo,
            String scene,
            Long villageId
    ) {
        AnnouncementRecord announcement = mapper.selectPublicByNo(
                requiredText(announcementNo, "公告编号", 64),
                normalizeScene(scene),
                positiveIdOrNull(villageId, "村庄编号不合法")
        );
        if (announcement == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return toPublicView(announcement);
    }

    public PageResult<AdminAnnouncementView> listAdmin(
            long operatorUserId,
            String keyword,
            String status,
            String publisherType,
            int page,
            int pageSize
    ) {
        requireReadCode(operatorUserId);
        String normalizedKeyword = optionalText(keyword, 100);
        String normalizedStatus = normalizeStatusFilter(status);
        String normalizedPublisher = normalizePublisherFilter(publisherType);
        ScopeSelection scope = scopeSelection(operatorUserId);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countAdmin(
                normalizedKeyword,
                normalizedStatus,
                normalizedPublisher,
                scope.mode(),
                scope.villageIds(),
                operatorUserId
        );
        List<AdminAnnouncementView> items = mapper.selectAdmin(
                normalizedKeyword,
                normalizedStatus,
                normalizedPublisher,
                scope.mode(),
                scope.villageIds(),
                operatorUserId,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toAdminView).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public AdminAnnouncementView getAdmin(
            long operatorUserId,
            String announcementNo
    ) {
        requireReadCode(operatorUserId);
        AnnouncementRecord announcement = requireAnnouncement(announcementNo);
        requireViewAccess(operatorUserId, announcement);
        return toAdminView(announcement);
    }

    @Transactional
    public AdminAnnouncementView create(
            long operatorUserId,
            AnnouncementCommand command
    ) {
        ValidatedAnnouncement validated = validate(operatorUserId, command);
        AnnouncementRecord announcement = new AnnouncementRecord();
        announcement.setAnnouncementNo("ANN-" + UUID.randomUUID());
        announcement.setTitle(validated.title());
        announcement.setSummary(validated.summary());
        announcement.setContent(validated.content());
        announcement.setPublisherType(validated.publisherType());
        announcement.setPublisherName(validated.publisherName());
        announcement.setTargetScope(validated.targetScope());
        announcement.setTargetVillageId(validated.targetVillageId());
        announcement.setCreatedBy(operatorUserId);
        announcement.setUpdatedBy(operatorUserId);
        announcement.setCreatedAt(now());
        mapper.insert(announcement);
        audit(
                operatorUserId,
                announcement.getTargetVillageId(),
                "CREATE_ANNOUNCEMENT",
                announcement.getAnnouncementNo(),
                validated.publisherType()
                        + ";target=" + validated.targetScope()
        );
        return toAdminView(mapper.selectByNo(announcement.getAnnouncementNo()));
    }

    @Transactional
    public AdminAnnouncementView updateDraft(
            long operatorUserId,
            String announcementNo,
            AnnouncementCommand command
    ) {
        AnnouncementRecord existing = mapper.selectByNoForUpdate(
                requiredText(announcementNo, "公告编号", 64)
        );
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "已发布或已下架公告不可修改"
            );
        }
        String publisherType = normalizePublisher(command.publisherType());
        if (!existing.getPublisherType().equals(publisherType)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "公告发布主体创建后不可更改"
            );
        }
        ValidatedAnnouncement validated = validate(operatorUserId, command);
        if (mapper.updateDraft(
                existing.getId(),
                validated.title(),
                validated.summary(),
                validated.content(),
                validated.publisherName(),
                validated.targetScope(),
                validated.targetVillageId(),
                operatorUserId
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "公告状态已变化");
        }
        audit(
                operatorUserId,
                validated.targetVillageId(),
                "UPDATE_ANNOUNCEMENT_DRAFT",
                existing.getAnnouncementNo(),
                validated.publisherType()
                        + ";target=" + validated.targetScope()
        );
        return toAdminView(mapper.selectByNo(existing.getAnnouncementNo()));
    }

    @Transactional
    public AdminAnnouncementView publish(
            long operatorUserId,
            String announcementNo
    ) {
        AnnouncementRecord announcement = mapper.selectByNoForUpdate(
                requiredText(announcementNo, "公告编号", 64)
        );
        if (announcement == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        requirePublisherAccess(
                operatorUserId,
                announcement.getPublisherType(),
                announcement.getTargetVillageId()
        );
        LocalDateTime now = now();
        if (mapper.publish(
                announcement.getId(),
                operatorUserId,
                now
        ) != 1) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "只有草稿公告可以发布"
            );
        }
        audit(
                operatorUserId,
                announcement.getTargetVillageId(),
                "PUBLISH_ANNOUNCEMENT",
                announcement.getAnnouncementNo(),
                announcement.getPublisherType()
                        + ";target=" + announcement.getTargetScope()
        );
        return toAdminView(mapper.selectByNo(announcement.getAnnouncementNo()));
    }

    @Transactional
    public AdminAnnouncementView offShelf(
            long operatorUserId,
            String announcementNo,
            String reason
    ) {
        AnnouncementRecord announcement = mapper.selectByNoForUpdate(
                requiredText(announcementNo, "公告编号", 64)
        );
        if (announcement == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String normalizedReason = requiredText(reason, "下架原因", 500);
        boolean supervised = permissionService.canAccess(
                operatorUserId,
                SUPERVISE_PERMISSION,
                null,
                null,
                null
        );
        if (!supervised) {
            requirePublisherAccess(
                    operatorUserId,
                    announcement.getPublisherType(),
                    announcement.getTargetVillageId()
            );
        }
        LocalDateTime now = now();
        if (mapper.offShelf(
                announcement.getId(),
                operatorUserId,
                normalizedReason,
                now
        ) != 1) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "只有已发布公告可以下架"
            );
        }
        audit(
                operatorUserId,
                announcement.getTargetVillageId(),
                "OFF_SHELF_ANNOUNCEMENT",
                announcement.getAnnouncementNo(),
                (supervised ? "SUPERVISE;" : "PUBLISHER;") + normalizedReason
        );
        return toAdminView(mapper.selectByNo(announcement.getAnnouncementNo()));
    }

    private ValidatedAnnouncement validate(
            long operatorUserId,
            AnnouncementCommand command
    ) {
        if (command == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "公告内容不能为空");
        }
        String title = requiredText(command.title(), "公告标题", 200);
        String summary = optionalText(command.summary(), 1000);
        String content = requiredText(command.content(), "公告正文", 100000);
        String publisherType = normalizePublisher(command.publisherType());
        String targetScope = normalizeTargetScope(command.targetScope());
        Long targetVillageId = positiveIdOrNull(
                command.targetVillageId(),
                "目标村庄编号不合法"
        );

        if ("PLATFORM".equals(publisherType)) {
            if (!List.of("PLATFORM", "VILLAGE").contains(targetScope)) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "平台公告只能面向全平台或指定村庄"
                );
            }
        } else if ("VILLAGE".equals(publisherType)) {
            if (!"VILLAGE".equals(targetScope) || targetVillageId == null) {
                throw new BusinessException(
                        ErrorCode.BAD_REQUEST,
                        "村级公告必须且只能面向本村"
                );
            }
        } else if (!"AUTOMOBILE".equals(targetScope)
                || targetVillageId != null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "广汽公告只能面向广汽业务范围"
            );
        }
        if ("VILLAGE".equals(targetScope) && targetVillageId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "目标村庄不能为空");
        }
        if (!"VILLAGE".equals(targetScope) && targetVillageId != null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "非村级目标不能指定村庄"
            );
        }

        requirePublisherAccess(
                operatorUserId,
                publisherType,
                targetVillageId
        );
        String publisherName = publisherName(publisherType, targetVillageId);
        return new ValidatedAnnouncement(
                title,
                summary,
                content,
                publisherType,
                publisherName,
                targetScope,
                targetVillageId
        );
    }

    private void requirePublisherAccess(
            long operatorUserId,
            String publisherType,
            Long targetVillageId
    ) {
        switch (publisherType) {
            case "PLATFORM" -> permissionService.requireAccess(
                    operatorUserId,
                    PUBLISHER_PLATFORM,
                    null,
                    null,
                    null
            );
            case "VILLAGE" -> {
                if (targetVillageId == null) {
                    throw new BusinessException(
                            ErrorCode.FORBIDDEN
                    );
                }
                villageAccessService.requireOperate(
                        operatorUserId,
                        PUBLISHER_VILLAGE,
                        targetVillageId
                );
            }
            case "AUTOMOBILE" -> {
                permissionService.requireAccess(
                        operatorUserId,
                        PUBLISHER_AUTOMOBILE,
                        null,
                        null,
                        null
                );
                if (!permissionService.permissionCodes(operatorUserId)
                        .contains("gac:access")) {
                    throw new BusinessException(ErrorCode.FORBIDDEN);
                }
            }
            default -> throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "公告发布主体不合法"
            );
        }
    }

    private String publisherName(String publisherType, Long villageId) {
        if ("PLATFORM".equals(publisherType)) {
            return "云上东石平台";
        }
        if ("AUTOMOBILE".equals(publisherType)) {
            return "广汽工作台";
        }
        VillageRecord village = villageMapper.selectById(villageId);
        if (village == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"ENABLED".equals(village.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "目标村庄当前不可用");
        }
        return village.getVillageName();
    }

    private void requireViewAccess(
            long operatorUserId,
            AnnouncementRecord announcement
    ) {
        if (permissionService.canAccess(
                operatorUserId,
                SUPERVISE_PERMISSION,
                null,
                null,
                null
        )) {
            return;
        }
        if (announcement.getCreatedBy() == operatorUserId) {
            return;
        }
        if ("VILLAGE".equals(announcement.getPublisherType())) {
            if (!permissionService.canAccess(
                    operatorUserId,
                    READ_PERMISSION,
                    null,
                    announcement.getTargetVillageId(),
                    null
            )) {
                throw new BusinessException(ErrorCode.FORBIDDEN);
            }
            return;
        }
        if ("AUTOMOBILE".equals(announcement.getPublisherType())
                && permissionService.permissionCodes(operatorUserId)
                .contains(PUBLISHER_AUTOMOBILE)
                && permissionService.permissionCodes(operatorUserId)
                .contains("gac:access")) {
            return;
        }
        if ("PLATFORM".equals(announcement.getPublisherType())
                && permissionService.canAccess(
                        operatorUserId,
                        PUBLISHER_PLATFORM,
                        null,
                        null,
                        null
                )) {
            return;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN);
    }

    private ScopeSelection scopeSelection(long operatorUserId) {
        if (permissionService.canAccess(
                operatorUserId,
                SUPERVISE_PERMISSION,
                null,
                null,
                null
        )) {
            return new ScopeSelection("ALL", List.of());
        }
        if (permissionService.permissionCodes(operatorUserId)
                .contains(PUBLISHER_VILLAGE)) {
            PermissionService.VillageAccessScope access =
                    permissionService.villageAccessScope(
                            operatorUserId,
                            READ_PERMISSION
                    );
            List<Long> villageIds = access.allowedVillageIds().isEmpty()
                    ? List.of(-1L)
                    : access.allowedVillageIds();
            return new ScopeSelection("VILLAGE", villageIds);
        }
        if (permissionService.permissionCodes(operatorUserId)
                .contains(PUBLISHER_AUTOMOBILE)) {
            return new ScopeSelection("AUTOMOBILE", List.of());
        }
        if (permissionService.permissionCodes(operatorUserId)
                .contains(PUBLISHER_PLATFORM)) {
            return new ScopeSelection("PLATFORM", List.of());
        }
        return new ScopeSelection("OWNER", List.of());
    }

    private AnnouncementRecord requireAnnouncement(String announcementNo) {
        AnnouncementRecord announcement = mapper.selectByNo(
                requiredText(announcementNo, "公告编号", 64)
        );
        if (announcement == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return announcement;
    }

    private String normalizePublisher(String value) {
        String normalized = requiredText(value, "发布主体", 32)
                .toUpperCase(Locale.ROOT);
        if (!PUBLISHERS.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "公告发布主体不合法");
        }
        return normalized;
    }

    private String normalizePublisherFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return normalizePublisher(value);
    }

    private String normalizeTargetScope(String value) {
        String normalized = requiredText(value, "公告范围", 32)
                .toUpperCase(Locale.ROOT);
        if (!TARGET_SCOPES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "公告范围不合法");
        }
        return normalized;
    }

    private String normalizeScene(String value) {
        if (value == null || value.isBlank()) {
            return "GENERAL";
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!SCENES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "公告场景不合法");
        }
        return normalized;
    }

    private String normalizeStatusFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "公告状态不合法");
        }
        return normalized;
    }

    private void requireReadCode(long userId) {
        if (!permissionService.permissionCodes(userId)
                .contains(READ_PERMISSION)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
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

    private PublicAnnouncementView toPublicView(AnnouncementRecord announcement) {
        return new PublicAnnouncementView(
                announcement.getAnnouncementNo(),
                announcement.getTitle(),
                announcement.getSummary(),
                announcement.getContent(),
                announcement.getPublisherType(),
                announcement.getPublisherName(),
                announcement.getTargetScope(),
                announcement.getTargetVillageId(),
                announcement.getTargetVillageName(),
                announcement.getPublishedAt()
        );
    }

    private AdminAnnouncementView toAdminView(AnnouncementRecord announcement) {
        return new AdminAnnouncementView(
                announcement.getAnnouncementNo(),
                announcement.getTitle(),
                announcement.getSummary(),
                announcement.getContent(),
                announcement.getPublisherType(),
                announcement.getPublisherName(),
                announcement.getTargetScope(),
                announcement.getTargetVillageId(),
                announcement.getTargetVillageName(),
                announcement.getStatus(),
                announcement.getPublishedAt(),
                announcement.getOffShelfAt(),
                announcement.getOffShelfByUserId(),
                announcement.getOffShelfReason(),
                announcement.getCreatedBy(),
                announcement.getUpdatedBy(),
                announcement.getCreatedAt(),
                announcement.getUpdatedAt()
        );
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private void audit(
            long operatorUserId,
            Long villageId,
            String actionCode,
            String announcementNo,
            String reason
    ) {
        auditService.record(
                operatorUserId,
                null,
                villageId,
                "SYSTEM",
                actionCode,
                "ANNOUNCEMENT",
                announcementNo,
                "SUCCESS",
                reason
        );
    }

    private record ValidatedAnnouncement(
            String title,
            String summary,
            String content,
            String publisherType,
            String publisherName,
            String targetScope,
            Long targetVillageId
    ) {
    }

    private record ScopeSelection(String mode, List<Long> villageIds) {
    }

    public record AnnouncementCommand(
            String title,
            String summary,
            String content,
            String publisherType,
            String targetScope,
            Long targetVillageId
    ) {
    }

    public record PageResult<T>(
            long total,
            int page,
            int pageSize,
            List<T> items
    ) {
    }

    public record PublicAnnouncementView(
            String announcementNo,
            String title,
            String summary,
            String content,
            String publisherType,
            String publisherName,
            String targetScope,
            Long targetVillageId,
            String targetVillageName,
            LocalDateTime publishedAt
    ) {
    }

    public record AdminAnnouncementView(
            String announcementNo,
            String title,
            String summary,
            String content,
            String publisherType,
            String publisherName,
            String targetScope,
            Long targetVillageId,
            String targetVillageName,
            String status,
            LocalDateTime publishedAt,
            LocalDateTime offShelfAt,
            Long offShelfByUserId,
            String offShelfReason,
            Long createdBy,
            Long updatedBy,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }
}
