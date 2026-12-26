package com.yunshangdongshi.tourism.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.application.FileService;
import com.yunshangdongshi.tourism.domain.TourismCategoryRecord;
import com.yunshangdongshi.tourism.domain.TourismContentRecord;
import com.yunshangdongshi.tourism.domain.TourismContentRevisionRecord;
import com.yunshangdongshi.tourism.domain.TourismReviewRecord;
import com.yunshangdongshi.tourism.persistence.TourismCategoryMapper;
import com.yunshangdongshi.tourism.persistence.TourismContentMapper;
import com.yunshangdongshi.village.application.VillageOperationalAccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class TourismContentService {
    public static final String READ_PERMISSION = "tourism:read";
    public static final String MANAGE_PERMISSION = "tourism:manage";
    public static final String VILLAGE_MANAGE_PERMISSION = "tourism:village:manage";
    public static final String REVIEW_PERMISSION = "tourism:review";

    private static final Set<String> CATEGORY_STATUSES = Set.of("ACTIVE", "DISABLED");
    private static final Set<String> CONTENT_SCOPES = Set.of("PUBLIC", "VILLAGE");
    private static final Set<String> CONTENT_STATUSES = Set.of(
            "DRAFT", "PUBLISHED", "OFF_SHELF"
    );
    private static final Pattern CATEGORY_CODE =
            Pattern.compile("^[A-Z][A-Z0-9_]{1,31}$");

    private final TourismCategoryMapper categoryMapper;
    private final TourismContentMapper contentMapper;
    private final PermissionService permissionService;
    private final VillageOperationalAccessService villageAccessService;
    private final FileService fileService;
    private final AuditService auditService;

    public TourismContentService(
            TourismCategoryMapper categoryMapper,
            TourismContentMapper contentMapper,
            PermissionService permissionService,
            VillageOperationalAccessService villageAccessService,
            FileService fileService,
            AuditService auditService
    ) {
        this.categoryMapper = categoryMapper;
        this.contentMapper = contentMapper;
        this.permissionService = permissionService;
        this.villageAccessService = villageAccessService;
        this.fileService = fileService;
        this.auditService = auditService;
    }

    public List<CategoryView> listPublicCategories() {
        return categoryMapper.selectActive().stream()
                .map(this::toCategoryView)
                .toList();
    }

    public PageResult<PublicContentSummaryView> listPublicContents(
            String keyword,
            String categoryCode,
            Long villageId,
            int page,
            int pageSize
    ) {
        String normalizedKeyword = optionalText(keyword, 100);
        String normalizedCategory = normalizeCategoryCodeFilter(categoryCode);
        Long normalizedVillageId = positiveIdOrNull(villageId, "村庄编号不合法");
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        LocalDateTime now = now();
        long total = contentMapper.countPublic(
                normalizedKeyword,
                normalizedCategory,
                normalizedVillageId,
                now
        );
        List<PublicContentSummaryView> items = contentMapper.selectPublic(
                normalizedKeyword,
                normalizedCategory,
                normalizedVillageId,
                now,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toPublicSummary).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public PublicContentDetailView getPublicContent(String contentNo) {
        TourismContentRecord content = contentMapper.selectPublicByNo(
                requiredText(contentNo, "内容编号", 64),
                now()
        );
        if (content == null || content.getPublishedRevisionId() == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        TourismContentRevisionRecord revision =
                contentMapper.selectRevision(content.getPublishedRevisionId());
        if (revision == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return new PublicContentDetailView(
                content.getContentNo(),
                content.getScopeType(),
                content.getVillageId(),
                content.getVillageName(),
                content.getCategoryCode(),
                content.getCategoryName(),
                revision.getRevisionNo(),
                revision.getTitle(),
                revision.getSummary(),
                revision.getBodyText(),
                safeImageUrl(revision.getCoverFileNo()),
                revision.getSourceName(),
                revision.getSourceReference(),
                revision.getSourcePublishedAt(),
                revision.getValidFrom(),
                revision.getValidUntil(),
                revision.getPublishedAt()
        );
    }

    public List<CategoryView> listAdminCategories(long operatorUserId) {
        requireReadCode(operatorUserId);
        return categoryMapper.selectAll().stream()
                .map(this::toCategoryView)
                .toList();
    }

    @Transactional
    public CategoryView createCategory(
            long operatorUserId,
            CategoryCommand command
    ) {
        requireGlobal(operatorUserId, MANAGE_PERMISSION);
        String code = categoryCode(command.categoryCode());
        String name = requiredText(command.categoryName(), "分类名称", 100);
        if (categoryMapper.selectByCode(code) != null
                || categoryMapper.selectByName(name) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "文旅分类编码或名称已存在");
        }
        TourismCategoryRecord category = new TourismCategoryRecord();
        category.setCategoryCode(code);
        category.setCategoryName(name);
        category.setSortOrder(command.sortOrder() == null ? 0 : command.sortOrder());
        category.setStatus(normalizeCategoryStatus(command.status(), "ACTIVE"));
        category.setCreatedBy(operatorUserId);
        category.setCreatedAt(now());
        categoryMapper.insert(category);
        audit(
                operatorUserId,
                null,
                null,
                "CREATE_TOURISM_CATEGORY",
                "TOURISM_CATEGORY",
                code,
                name
        );
        return toCategoryView(categoryMapper.selectByCode(code));
    }

    @Transactional
    public CategoryView updateCategory(
            long operatorUserId,
            String categoryCode,
            CategoryUpdateCommand command
    ) {
        requireGlobal(operatorUserId, MANAGE_PERMISSION);
        TourismCategoryRecord existing = requireCategory(categoryCode);
        String name = requiredText(command.categoryName(), "分类名称", 100);
        TourismCategoryRecord sameName = categoryMapper.selectByName(name);
        if (sameName != null && !sameName.getId().equals(existing.getId())) {
            throw new BusinessException(ErrorCode.CONFLICT, "文旅分类名称已存在");
        }
        int sortOrder = command.sortOrder() == null
                ? existing.getSortOrder() : command.sortOrder();
        String status = normalizeCategoryStatus(command.status(), existing.getStatus());
        categoryMapper.update(existing.getId(), name, sortOrder, status);
        audit(
                operatorUserId,
                null,
                null,
                "UPDATE_TOURISM_CATEGORY",
                "TOURISM_CATEGORY",
                existing.getCategoryCode(),
                name + ";" + status
        );
        return toCategoryView(categoryMapper.selectById(existing.getId()));
    }

    public PageResult<ContentSummaryView> listAdminContents(
            long operatorUserId,
            String keyword,
            String scopeType,
            String status,
            String categoryCode,
            Long villageId,
            int page,
            int pageSize
    ) {
        requireReadCode(operatorUserId);
        String normalizedKeyword = optionalText(keyword, 100);
        String normalizedScope = normalizeScopeFilter(scopeType);
        String normalizedStatus = normalizeStatusFilter(status);
        String normalizedCategory = normalizeCategoryCodeFilter(categoryCode);
        Long normalizedVillageId = positiveIdOrNull(villageId, "村庄编号不合法");

        PermissionService.VillageAccessScope access =
                permissionService.villageAccessScope(
                        operatorUserId,
                        READ_PERMISSION
                );
        boolean restrictVillages = !access.allVillages();
        List<Long> villageIds = access.allowedVillageIds();
        if (restrictVillages && normalizedVillageId != null
                && !villageIds.contains(normalizedVillageId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (restrictVillages && villageIds.isEmpty()) {
            villageIds = List.of(-1L);
        }

        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = contentMapper.countAdmin(
                normalizedKeyword,
                normalizedScope,
                normalizedStatus,
                normalizedCategory,
                normalizedVillageId,
                restrictVillages,
                villageIds
        );
        List<ContentSummaryView> items = contentMapper.selectAdmin(
                normalizedKeyword,
                normalizedScope,
                normalizedStatus,
                normalizedCategory,
                normalizedVillageId,
                restrictVillages,
                villageIds,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toAdminSummary).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public AdminContentDetailView getAdminContent(
            long operatorUserId,
            String contentNo
    ) {
        requireReadCode(operatorUserId);
        TourismContentRecord content = requireContent(contentNo);
        requireReadContent(operatorUserId, content);
        return toAdminDetail(operatorUserId, content);
    }

    @Transactional
    public AdminContentDetailView createContent(
            long operatorUserId,
            ContentCommand command
    ) {
        ValidatedContent validated = validateContent(operatorUserId, command);
        requireWriteAccess(operatorUserId, validated.scopeType(), validated.villageId());

        TourismContentRecord content = new TourismContentRecord();
        content.setContentNo("TCO-" + UUID.randomUUID());
        content.setScopeType(validated.scopeType());
        content.setVillageId(validated.villageId());
        content.setCategoryId(validated.categoryId());
        content.setCreatedBy(operatorUserId);
        content.setCreatedAt(now());
        contentMapper.insertContent(content);
        insertRevision(operatorUserId, content.getId(), 1, validated);
        audit(
                operatorUserId,
                content.getScopeType(),
                content.getVillageId(),
                "CREATE_TOURISM_CONTENT",
                "TOURISM_CONTENT",
                content.getContentNo(),
                "revision=1"
        );
        return toAdminDetail(
                operatorUserId,
                contentMapper.selectByNo(content.getContentNo())
        );
    }

    @Transactional
    public AdminContentDetailView updateContent(
            long operatorUserId,
            String contentNo,
            ContentCommand command
    ) {
        TourismContentRecord existing =
                contentMapper.selectByNoForUpdate(
                        requiredText(contentNo, "内容编号", 64)
                );
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        requireWriteAccess(
                operatorUserId,
                existing.getScopeType(),
                existing.getVillageId()
        );
        ValidatedContent validated = validateContent(operatorUserId, command);
        if (!existing.getScopeType().equals(validated.scopeType())
                || !java.util.Objects.equals(
                        existing.getVillageId(),
                        validated.villageId()
                )) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "内容所属范围和村庄创建后不可更改"
            );
        }
        int nextRevision = existing.getCurrentRevisionNo() + 1;
        insertRevision(
                operatorUserId,
                existing.getId(),
                nextRevision,
                validated
        );
        audit(
                operatorUserId,
                existing.getScopeType(),
                existing.getVillageId(),
                "UPDATE_TOURISM_CONTENT",
                "TOURISM_CONTENT",
                existing.getContentNo(),
                "revision=" + nextRevision
        );
        return toAdminDetail(
                operatorUserId,
                contentMapper.selectByNo(existing.getContentNo())
        );
    }

    @Transactional
    public AdminContentDetailView submitReview(
            long operatorUserId,
            String contentNo
    ) {
        TourismContentRecord content =
                contentMapper.selectByNoForUpdate(
                        requiredText(contentNo, "内容编号", 64)
                );
        if (content == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"PUBLIC".equals(content.getScopeType())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "村级文旅内容无需事前送审，由有效负责人直接发布"
            );
        }
        requireGlobal(operatorUserId, MANAGE_PERMISSION);
        TourismContentRevisionRecord revision = requireCurrentRevision(content);
        if (contentMapper.markPendingReview(revision.getId()) != 1) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "当前版本不可提交审核"
            );
        }
        recordReview(
                content,
                revision,
                "SUBMIT_REVIEW",
                operatorUserId,
                null
        );
        audit(
                operatorUserId,
                content.getScopeType(),
                content.getVillageId(),
                "SUBMIT_TOURISM_REVIEW",
                "TOURISM_CONTENT",
                content.getContentNo(),
                "revision=" + revision.getRevisionNo()
        );
        return toAdminDetail(
                operatorUserId,
                contentMapper.selectByNo(content.getContentNo())
        );
    }

    @Transactional
    public AdminContentDetailView review(
            long operatorUserId,
            String contentNo,
            boolean approved,
            String reason
    ) {
        requireGlobal(operatorUserId, REVIEW_PERMISSION);
        TourismContentRecord content =
                contentMapper.selectByNoForUpdate(
                        requiredText(contentNo, "内容编号", 64)
                );
        if (content == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        TourismContentRevisionRecord revision = requireCurrentRevision(content);
        String normalizedReason = optionalText(reason, 500);
        if ("PUBLIC".equals(content.getScopeType())) {
            if (!"PENDING_REVIEW".equals(revision.getReviewStatus())) {
                throw new BusinessException(
                        ErrorCode.CONFLICT,
                        "当前公共内容版本不在待审核状态"
                );
            }
        } else if (!("OFF_SHELF".equals(content.getStatus())
                && "PLATFORM".equals(content.getOffShelfSource()))) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "村级内容首次发布无需平台事前审核"
            );
        } else if (!List.of("DRAFT", "REJECTED", "PENDING_REVIEW")
                .contains(revision.getReviewStatus())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "平台下架后的修正版本不可审核"
            );
        }
        if (!approved && normalizedReason == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "驳回原因不能为空");
        }
        if (!"PENDING_REVIEW".equals(revision.getReviewStatus())
                && contentMapper.markPendingReview(revision.getId()) != 1) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "当前版本不可进入平台监督审核"
            );
        }
        String decision = approved ? "APPROVED" : "REJECTED";
        LocalDateTime reviewedAt = now();
        if (contentMapper.reviewRevision(
                revision.getId(),
                decision,
                operatorUserId,
                reviewedAt,
                normalizedReason
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "审核状态已变化");
        }
        recordReview(
                content,
                revision,
                approved ? "APPROVE" : "REJECT",
                operatorUserId,
                normalizedReason
        );
        audit(
                operatorUserId,
                content.getScopeType(),
                content.getVillageId(),
                approved ? "APPROVE_TOURISM_CONTENT" : "REJECT_TOURISM_CONTENT",
                "TOURISM_CONTENT",
                content.getContentNo(),
                normalizedReason
        );
        return toAdminDetail(
                operatorUserId,
                contentMapper.selectByNo(content.getContentNo())
        );
    }

    @Transactional
    public AdminContentDetailView publish(
            long operatorUserId,
            String contentNo
    ) {
        TourismContentRecord content =
                contentMapper.selectByNoForUpdate(
                        requiredText(contentNo, "内容编号", 64)
                );
        if (content == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        TourismContentRevisionRecord revision = requireCurrentRevision(content);
        boolean platformSupervisedVillage =
                "VILLAGE".equals(content.getScopeType())
                        && "OFF_SHELF".equals(content.getStatus())
                        && "PLATFORM".equals(content.getOffShelfSource());

        if ("PUBLIC".equals(content.getScopeType())) {
            requireGlobal(operatorUserId, MANAGE_PERMISSION);
            if (!"APPROVED".equals(revision.getReviewStatus())) {
                throw new BusinessException(
                        ErrorCode.CONFLICT,
                        "公共文旅内容发布前必须完成人工审核"
                );
            }
        } else if (platformSupervisedVillage) {
            requireGlobal(operatorUserId, REVIEW_PERMISSION);
            if (!"APPROVED".equals(revision.getReviewStatus())) {
                throw new BusinessException(
                        ErrorCode.CONFLICT,
                        "平台下架后的村级内容必须审核通过后发布"
                );
            }
        } else {
            villageAccessService.requireOperate(
                    operatorUserId,
                    VILLAGE_MANAGE_PERMISSION,
                    content.getVillageId()
            );
            if (!"DRAFT".equals(revision.getReviewStatus())) {
                throw new BusinessException(
                        ErrorCode.CONFLICT,
                        "村级内容当前版本不可直接发布"
                );
            }
        }

        LocalDateTime publishedAt = now();
        if (revision.getValidUntil() != null
                && !revision.getValidUntil().isAfter(publishedAt)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "有效期已结束的内容不能发布"
            );
        }
        if (revision.getCoverFileNo() != null) {
            safeRequiredImageUrl(revision.getCoverFileNo());
        }
        if (content.getPublishedRevisionId() != null
                && !content.getPublishedRevisionId().equals(revision.getId())) {
            contentMapper.markSuperseded(content.getPublishedRevisionId());
        }
        if (contentMapper.markRevisionPublished(
                revision.getId(),
                publishedAt
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "版本发布状态已变化");
        }
        if (contentMapper.markContentPublished(
                content.getId(),
                revision.getId(),
                publishedAt
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "内容状态已变化");
        }
        String publishReason = platformSupervisedVillage
                ? "平台监督审核后发布"
                : ("PUBLIC".equals(content.getScopeType())
                        ? "平台人工审核后发布"
                        : "村级负责人直接发布，无需事前审批");
        recordReview(
                content,
                revision,
                "PUBLISH",
                operatorUserId,
                publishReason
        );
        audit(
                operatorUserId,
                content.getScopeType(),
                content.getVillageId(),
                "PUBLISH_TOURISM_CONTENT",
                "TOURISM_CONTENT",
                content.getContentNo(),
                publishReason + ";revision=" + revision.getRevisionNo()
        );
        return toAdminDetail(
                operatorUserId,
                contentMapper.selectByNo(content.getContentNo())
        );
    }

    @Transactional
    public AdminContentDetailView offShelf(
            long operatorUserId,
            String contentNo,
            String reason
    ) {
        TourismContentRecord content =
                contentMapper.selectByNoForUpdate(
                        requiredText(contentNo, "内容编号", 64)
                );
        if (content == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"PUBLISHED".equals(content.getStatus())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "只有已发布内容可以下架"
            );
        }
        String normalizedReason = requiredText(reason, "下架原因", 500);
        String source;
        if ("PUBLIC".equals(content.getScopeType())) {
            requireGlobal(operatorUserId, REVIEW_PERMISSION);
            source = "PLATFORM";
        } else if (permissionService.permissionCodes(operatorUserId)
                .contains(REVIEW_PERMISSION)) {
            requireGlobal(operatorUserId, REVIEW_PERMISSION);
            source = "PLATFORM";
        } else {
            villageAccessService.requireOperate(
                    operatorUserId,
                    VILLAGE_MANAGE_PERMISSION,
                    content.getVillageId()
            );
            source = "VILLAGE";
        }
        if (content.getPublishedRevisionId() == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "内容缺少已发布版本");
        }
        LocalDateTime offShelfAt = now();
        if (contentMapper.markContentOffShelf(
                content.getId(),
                offShelfAt,
                operatorUserId,
                source
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "内容状态已变化");
        }
        TourismContentRevisionRecord publishedRevision =
                contentMapper.selectRevision(content.getPublishedRevisionId());
        recordReview(
                content,
                publishedRevision,
                source.equals("PLATFORM")
                        ? "PLATFORM_OFF_SHELF" : "VILLAGE_OFF_SHELF",
                operatorUserId,
                normalizedReason
        );
        audit(
                operatorUserId,
                content.getScopeType(),
                content.getVillageId(),
                "OFF_SHELF_TOURISM_CONTENT",
                "TOURISM_CONTENT",
                content.getContentNo(),
                source + ";" + normalizedReason
        );
        return toAdminDetail(
                operatorUserId,
                contentMapper.selectByNo(content.getContentNo())
        );
    }

    private AdminContentDetailView toAdminDetail(
            long operatorUserId,
            TourismContentRecord content
    ) {
        TourismContentRevisionRecord current =
                content.getCurrentRevisionId() == null
                        ? null
                        : contentMapper.selectRevision(content.getCurrentRevisionId());
        TourismContentRevisionRecord published =
                content.getPublishedRevisionId() == null
                        ? null
                        : contentMapper.selectRevision(content.getPublishedRevisionId());
        return new AdminContentDetailView(
                toAdminSummary(content),
                content.getCurrentRevisionId(),
                content.getPublishedRevisionId(),
                toRevisionView(current),
                toRevisionView(published),
                contentMapper.listRevisions(content.getId()).stream()
                        .map(this::toRevisionView)
                        .toList(),
                contentMapper.listReviews(content.getId()).stream()
                        .map(this::toReviewView)
                        .toList()
        );
    }

    private ValidatedContent validateContent(
            long operatorUserId,
            ContentCommand command
    ) {
        if (command == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文旅内容不能为空");
        }
        String scopeType = normalizeScope(command.scopeType());
        Long villageId = positiveIdOrNull(command.villageId(), "村庄编号不合法");
        if ("PUBLIC".equals(scopeType) && villageId != null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "公共文旅内容不能指定村庄"
            );
        }
        if ("VILLAGE".equals(scopeType) && villageId == null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "村级文旅内容必须指定村庄"
            );
        }
        TourismCategoryRecord category = requireActiveCategory(command.categoryId());
        String title = requiredText(command.title(), "标题", 200);
        String summary = optionalText(command.summary(), 1000);
        String bodyText = requiredText(command.bodyText(), "正文", 100000);
        String sourceName = requiredText(command.sourceName(), "来源名称", 200);
        String sourceReference = optionalText(command.sourceReference(), 500);
        String coverFileNo = optionalText(command.coverFileNo(), 64);
        if (coverFileNo != null) {
            fileService.requireOwnedImage(operatorUserId, coverFileNo);
        }
        LocalDateTime sourcePublishedAt = utcOrNull(command.sourcePublishedAt());
        LocalDateTime validFrom = utcOrNull(command.validFrom());
        LocalDateTime validUntil = utcOrNull(command.validUntil());
        if (validFrom != null && validUntil != null
                && !validFrom.isBefore(validUntil)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "有效期结束时间必须晚于开始时间"
            );
        }
        return new ValidatedContent(
                scopeType,
                villageId,
                category.getId(),
                title,
                summary,
                bodyText,
                coverFileNo,
                sourceName,
                sourceReference,
                sourcePublishedAt,
                validFrom,
                validUntil
        );
    }

    private void insertRevision(
            long operatorUserId,
            long contentId,
            int revisionNo,
            ValidatedContent validated
    ) {
        LocalDateTime createdAt = now();
        TourismContentRevisionRecord revision =
                new TourismContentRevisionRecord();
        revision.setContentId(contentId);
        revision.setRevisionNo(revisionNo);
        revision.setTitle(validated.title());
        revision.setSummary(validated.summary());
        revision.setBodyText(validated.bodyText());
        revision.setCoverFileNo(validated.coverFileNo());
        revision.setSourceName(validated.sourceName());
        revision.setSourceReference(validated.sourceReference());
        revision.setSourcePublishedAt(validated.sourcePublishedAt());
        revision.setValidFrom(validated.validFrom());
        revision.setValidUntil(validated.validUntil());
        revision.setCreatedBy(operatorUserId);
        revision.setCreatedAt(createdAt);
        contentMapper.insertRevision(revision);
        contentMapper.updateCurrentRevision(contentId, revision.getId(), createdAt);
    }

    private void requireWriteAccess(
            long operatorUserId,
            String scopeType,
            Long villageId
    ) {
        if ("PUBLIC".equals(scopeType)) {
            requireGlobal(operatorUserId, MANAGE_PERMISSION);
        } else {
            villageAccessService.requireOperate(
                    operatorUserId,
                    VILLAGE_MANAGE_PERMISSION,
                    villageId
            );
        }
    }

    private void requireReadContent(
            long operatorUserId,
            TourismContentRecord content
    ) {
        if ("PUBLIC".equals(content.getScopeType())) {
            return;
        }
        if (!permissionService.canAccess(
                operatorUserId,
                READ_PERMISSION,
                content.getOrganizationId(),
                content.getVillageId(),
                null
        )) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private TourismContentRevisionRecord requireCurrentRevision(
            TourismContentRecord content
    ) {
        if (content.getCurrentRevisionId() == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "内容缺少当前版本");
        }
        TourismContentRevisionRecord revision =
                contentMapper.selectRevision(content.getCurrentRevisionId());
        if (revision == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "内容当前版本不存在");
        }
        return revision;
    }

    private TourismContentRecord requireContent(String contentNo) {
        TourismContentRecord content = contentMapper.selectByNo(
                requiredText(contentNo, "内容编号", 64)
        );
        if (content == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return content;
    }

    private TourismCategoryRecord requireCategory(String categoryCode) {
        TourismCategoryRecord category = categoryMapper.selectByCode(
                categoryCode(categoryCode)
        );
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return category;
    }

    private TourismCategoryRecord requireActiveCategory(Long categoryId) {
        if (categoryId == null || categoryId <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文旅分类不能为空");
        }
        TourismCategoryRecord category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"ACTIVE".equals(category.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "文旅分类已停用");
        }
        return category;
    }

    private void recordReview(
            TourismContentRecord content,
            TourismContentRevisionRecord revision,
            String actionCode,
            long operatorUserId,
            String reason
    ) {
        TourismReviewRecord review = new TourismReviewRecord();
        review.setReviewNo("TRV-" + UUID.randomUUID());
        review.setContentId(content.getId());
        review.setRevisionId(revision.getId());
        review.setActionCode(actionCode);
        review.setOperatorUserId(operatorUserId);
        review.setReason(reason);
        review.setCreatedAt(now());
        contentMapper.insertReview(review);
    }

    private void requireReadCode(long operatorUserId) {
        if (!permissionService.permissionCodes(operatorUserId)
                .contains(READ_PERMISSION)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private void requireGlobal(long operatorUserId, String permissionCode) {
        permissionService.requireAccess(
                operatorUserId,
                permissionCode,
                null,
                null,
                null
        );
    }

    private String categoryCode(String value) {
        String normalized = requiredText(value, "分类编码", 32)
                .toUpperCase(Locale.ROOT);
        if (!CATEGORY_CODE.matcher(normalized).matches()) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "分类编码只能包含大写字母、数字和下划线"
            );
        }
        return normalized;
    }

    private String normalizeCategoryCodeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return categoryCode(value);
    }

    private String normalizeCategoryStatus(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!CATEGORY_STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分类状态不合法");
        }
        return normalized;
    }

    private String normalizeScope(String value) {
        String normalized = requiredText(value, "内容范围", 24)
                .toUpperCase(Locale.ROOT);
        if (!CONTENT_SCOPES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "内容范围不合法");
        }
        return normalized;
    }

    private String normalizeScopeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return normalizeScope(value);
    }

    private String normalizeStatusFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!CONTENT_STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "内容状态不合法");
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

    private LocalDateTime utcOrNull(Instant value) {
        return value == null
                ? null
                : LocalDateTime.ofInstant(value, ZoneOffset.UTC);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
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

    private URI safeImageUrl(String fileNo) {
        if (fileNo == null) {
            return null;
        }
        try {
            return fileService.getPublicImageUrl(fileNo);
        } catch (BusinessException exception) {
            return null;
        }
    }

    private void safeRequiredImageUrl(String fileNo) {
        try {
            fileService.getPublicImageUrl(fileNo);
        } catch (BusinessException exception) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "封面图片当前不可公开使用"
            );
        }
    }

    private CategoryView toCategoryView(TourismCategoryRecord category) {
        return new CategoryView(
                category.getId(),
                category.getCategoryCode(),
                category.getCategoryName(),
                category.getSortOrder(),
                category.getStatus()
        );
    }

    private ContentSummaryView toAdminSummary(TourismContentRecord content) {
        return new ContentSummaryView(
                content.getContentNo(),
                content.getScopeType(),
                content.getVillageId(),
                content.getVillageName(),
                content.getCategoryCode(),
                content.getCategoryName(),
                content.getStatus(),
                content.getCurrentRevisionNo(),
                content.getCurrentTitle(),
                content.getCurrentReviewStatus(),
                content.getPublishedAt(),
                content.getOffShelfAt(),
                content.getOffShelfSource(),
                content.getCreatedAt(),
                content.getUpdatedAt()
        );
    }

    private PublicContentSummaryView toPublicSummary(
            TourismContentRecord content
    ) {
        return new PublicContentSummaryView(
                content.getContentNo(),
                content.getScopeType(),
                content.getVillageId(),
                content.getVillageName(),
                content.getCategoryCode(),
                content.getCategoryName(),
                content.getCurrentRevisionNo(),
                content.getCurrentTitle(),
                content.getCurrentSummary(),
                safeImageUrl(content.getCurrentCoverFileNo()),
                content.getCurrentSourceName(),
                content.getCurrentValidFrom(),
                content.getCurrentValidUntil(),
                content.getCurrentPublishedAt()
        );
    }

    private RevisionView toRevisionView(TourismContentRevisionRecord revision) {
        if (revision == null) {
            return null;
        }
        return new RevisionView(
                revision.getId(),
                revision.getRevisionNo(),
                revision.getTitle(),
                revision.getSummary(),
                revision.getBodyText(),
                revision.getCoverFileNo(),
                revision.getSourceName(),
                revision.getSourceReference(),
                revision.getSourcePublishedAt(),
                revision.getValidFrom(),
                revision.getValidUntil(),
                revision.getReviewStatus(),
                revision.getReviewedBy(),
                revision.getReviewedAt(),
                revision.getReviewReason(),
                revision.getCreatedBy(),
                revision.getCreatedAt(),
                revision.getPublishedAt()
        );
    }

    private ReviewView toReviewView(TourismReviewRecord review) {
        return new ReviewView(
                review.getReviewNo(),
                review.getRevisionId(),
                review.getActionCode(),
                review.getOperatorUserId(),
                review.getReason(),
                review.getCreatedAt()
        );
    }

    private void audit(
            long operatorUserId,
            String scopeType,
            Long villageId,
            String actionCode,
            String objectType,
            String objectId,
            String reason
    ) {
        auditService.record(
                operatorUserId,
                null,
                villageId,
                "TOURISM",
                actionCode,
                objectType,
                objectId,
                "SUCCESS",
                reason
        );
    }

    private record ValidatedContent(
            String scopeType,
            Long villageId,
            Long categoryId,
            String title,
            String summary,
            String bodyText,
            String coverFileNo,
            String sourceName,
            String sourceReference,
            LocalDateTime sourcePublishedAt,
            LocalDateTime validFrom,
            LocalDateTime validUntil
    ) {
    }

    public record CategoryCommand(
            String categoryCode,
            String categoryName,
            Integer sortOrder,
            String status
    ) {
    }

    public record CategoryUpdateCommand(
            String categoryName,
            Integer sortOrder,
            String status
    ) {
    }

    public record ContentCommand(
            String scopeType,
            Long villageId,
            Long categoryId,
            String title,
            String summary,
            String bodyText,
            String coverFileNo,
            String sourceName,
            String sourceReference,
            Instant sourcePublishedAt,
            Instant validFrom,
            Instant validUntil
    ) {
    }

    public record CategoryView(
            Long categoryId,
            String categoryCode,
            String categoryName,
            int sortOrder,
            String status
    ) {
    }

    public record ContentSummaryView(
            String contentNo,
            String scopeType,
            Long villageId,
            String villageName,
            String categoryCode,
            String categoryName,
            String status,
            Integer revisionNo,
            String title,
            String reviewStatus,
            LocalDateTime publishedAt,
            LocalDateTime offShelfAt,
            String offShelfSource,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record RevisionView(
            Long revisionId,
            int revisionNo,
            String title,
            String summary,
            String bodyText,
            String coverFileNo,
            String sourceName,
            String sourceReference,
            LocalDateTime sourcePublishedAt,
            LocalDateTime validFrom,
            LocalDateTime validUntil,
            String reviewStatus,
            Long reviewedBy,
            LocalDateTime reviewedAt,
            String reviewReason,
            Long createdBy,
            LocalDateTime createdAt,
            LocalDateTime publishedAt
    ) {
    }

    public record ReviewView(
            String reviewNo,
            Long revisionId,
            String actionCode,
            Long operatorUserId,
            String reason,
            LocalDateTime createdAt
    ) {
    }

    public record AdminContentDetailView(
            ContentSummaryView summary,
            Long currentRevisionId,
            Long publishedRevisionId,
            RevisionView currentRevision,
            RevisionView publishedRevision,
            List<RevisionView> revisions,
            List<ReviewView> reviews
    ) {
    }

    public record PublicContentSummaryView(
            String contentNo,
            String scopeType,
            Long villageId,
            String villageName,
            String categoryCode,
            String categoryName,
            int revisionNo,
            String title,
            String summary,
            URI coverImageUrl,
            String sourceName,
            LocalDateTime validFrom,
            LocalDateTime validUntil,
            LocalDateTime publishedAt
    ) {
    }

    public record PublicContentDetailView(
            String contentNo,
            String scopeType,
            Long villageId,
            String villageName,
            String categoryCode,
            String categoryName,
            int revisionNo,
            String title,
            String summary,
            String bodyText,
            URI coverImageUrl,
            String sourceName,
            String sourceReference,
            LocalDateTime sourcePublishedAt,
            LocalDateTime validFrom,
            LocalDateTime validUntil,
            LocalDateTime publishedAt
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
