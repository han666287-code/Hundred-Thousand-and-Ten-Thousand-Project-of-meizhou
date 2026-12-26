package com.yunshangdongshi.system.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.application.IdentityProfileService;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.system.domain.ShareLinkRecord;
import com.yunshangdongshi.system.domain.ShareOrderAttributionRecord;
import com.yunshangdongshi.system.domain.ShareVisitRecord;
import com.yunshangdongshi.system.persistence.ShareMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ShareService {
    public static final String READ_PERMISSION = "share:read";

    private static final String TARGET_PRODUCT = "PRODUCT";
    private static final Set<String> STATUSES = Set.of("ACTIVE", "DISABLED");
    private static final int DETAIL_RECORD_LIMIT = 100;

    private final ShareMapper mapper;
    private final PermissionService permissionService;
    private final IdentityProfileService identityProfileService;
    private final Map<String, ShareTargetResolver> targetResolvers;

    public ShareService(
            ShareMapper mapper,
            PermissionService permissionService,
            IdentityProfileService identityProfileService,
            List<ShareTargetResolver> targetResolvers
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.identityProfileService = identityProfileService;
        this.targetResolvers = new LinkedHashMap<>();
        for (ShareTargetResolver resolver : targetResolvers) {
            String targetType = normalizeResolverType(resolver.targetType());
            if (this.targetResolvers.put(targetType, resolver) != null) {
                throw new IllegalStateException(
                        "Duplicate share target resolver: " + targetType
                );
            }
        }
    }

    @Transactional
    public PublicShareView create(
            long sharerUserId,
            String targetType,
            Long targetId,
            String source
    ) {
        requireActiveUser(sharerUserId);
        String normalizedType = normalizeTargetType(targetType);
        long normalizedTargetId = positiveId(targetId, "分享目标编号不合法");
        String normalizedSource = requiredText(source, "分享来源", 100);
        ShareTargetResolver.ShareTarget target =
                resolvePublic(normalizedType, normalizedTargetId);
        if (target.villageId() == null || target.villageId() <= 0) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "分享目标缺少村庄范围"
            );
        }
        LocalDateTime now = now();
        ShareLinkRecord link = new ShareLinkRecord();
        link.setShareCode("SHR-" + UUID.randomUUID());
        link.setSharerUserId(sharerUserId);
        link.setTargetType(normalizedType);
        link.setTargetId(target.targetId());
        link.setTargetNo(requiredText(target.targetNo(), "分享目标编号", 64));
        link.setTargetName(requiredText(target.targetName(), "分享目标名称", 200));
        link.setVillageId(target.villageId());
        link.setSource(normalizedSource);
        link.setStatus("ACTIVE");
        link.setCreatedAt(now);
        link.setUpdatedAt(now);
        mapper.insertLink(link);
        return toPublicView(mapper.selectByCode(link.getShareCode()));
    }

    public PublicShareView getPublic(String shareCode) {
        ShareLinkRecord link = requireActiveLink(
                requiredText(shareCode, "分享码", 64)
        );
        ShareTargetResolver.ShareTarget target = resolvePublic(
                link.getTargetType(),
                link.getTargetId()
        );
        return toPublicView(link, target);
    }

    @Transactional
    public VisitResult recordVisit(String shareCode, Long visitorUserId) {
        ShareLinkRecord link = requireActiveLink(
                requiredText(shareCode, "分享码", 64)
        );
        resolvePublic(link.getTargetType(), link.getTargetId());
        if (visitorUserId != null) {
            requireActiveUser(visitorUserId);
        }
        LocalDateTime visitedAt = now();
        ShareVisitRecord visit = new ShareVisitRecord();
        visit.setVisitNo("SHV-" + UUID.randomUUID());
        visit.setShareLinkId(link.getId());
        visit.setShareCode(link.getShareCode());
        visit.setVisitorUserId(visitorUserId);
        visit.setVisitedAt(visitedAt);
        mapper.insertVisit(visit);
        return new VisitResult(
                visit.getVisitNo(),
                link.getShareCode(),
                visit.getVisitorUserId(),
                visit.getVisitedAt()
        );
    }

    @Transactional
    public ShareStatusView disable(long operatorUserId, String shareCode) {
        requireActiveUser(operatorUserId);
        ShareLinkRecord link = mapper.selectByCodeForUpdate(
                requiredText(shareCode, "分享码", 64)
        );
        if (link == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!link.getSharerUserId().equals(operatorUserId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if ("DISABLED".equals(link.getStatus())) {
            return toStatusView(link);
        }
        LocalDateTime disabledAt = now();
        if (mapper.disable(
                link.getId(),
                operatorUserId,
                disabledAt
        ) != 1) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "分享链接状态已变化"
            );
        }
        return new ShareStatusView(
                link.getShareCode(),
                "DISABLED",
                disabledAt
        );
    }

    public PageResult<AdminShareView> listAdmin(
            long operatorUserId,
            String targetType,
            Long targetId,
            Long villageId,
            String status,
            int page,
            int pageSize
    ) {
        requireReadPermission(operatorUserId);
        String normalizedTargetType = optionalTargetType(targetType);
        Long normalizedTargetId = optionalPositiveId(
                targetId,
                "分享目标编号不合法"
        );
        Long normalizedVillageId = optionalPositiveId(
                villageId,
                "村庄编号不合法"
        );
        String normalizedStatus = optionalStatus(status);
        ScopeSelection scope = scopeSelection(operatorUserId);
        if (!scope.allVillages()
                && normalizedVillageId != null
                && !scope.villageIds().contains(normalizedVillageId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        List<Long> queryVillageIds = scope.allVillages()
                ? List.of()
                : (scope.villageIds().isEmpty()
                ? List.of(-1L)
                : scope.villageIds());
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(pageSize, 1), 100);
        long total = mapper.countAdmin(
                normalizedTargetType,
                normalizedTargetId,
                normalizedVillageId,
                normalizedStatus,
                !scope.allVillages(),
                queryVillageIds
        );
        List<AdminShareView> items = mapper.selectAdmin(
                normalizedTargetType,
                normalizedTargetId,
                normalizedVillageId,
                normalizedStatus,
                !scope.allVillages(),
                queryVillageIds,
                safeSize,
                (safePage - 1) * safeSize
        ).stream().map(this::toAdminView).toList();
        return new PageResult<>(total, safePage, safeSize, items);
    }

    public AdminShareDetailView getAdmin(
            long operatorUserId,
            String shareCode
    ) {
        requireReadPermission(operatorUserId);
        ShareLinkRecord link = requireLink(
                requiredText(shareCode, "分享码", 64)
        );
        if (!permissionService.canAccess(
                operatorUserId,
                READ_PERMISSION,
                null,
                link.getVillageId(),
                null
        )) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return new AdminShareDetailView(
                toAdminView(link),
                mapper.selectVisits(
                        link.getShareCode(),
                        DETAIL_RECORD_LIMIT
                ).stream().map(this::toAdminVisit).toList(),
                mapper.selectAttributions(
                        link.getShareCode(),
                        DETAIL_RECORD_LIMIT
                ).stream().map(this::toAdminAttribution).toList()
        );
    }

    @Transactional
    public ShareAttributionResult attributeOrder(
            OrderAttributionCommand command
    ) {
        if (command == null
                || command.shareCode() == null
                || command.shareCode().isBlank()) {
            return null;
        }
        String orderNo = requiredText(
                command.orderNo(),
                "订单编号",
                64
        );
        ShareOrderAttributionRecord existing =
                mapper.selectAttributionByOrderNo(orderNo);
        if (existing != null) {
            return new ShareAttributionResult(
                    toAttributionView(existing),
                    false
            );
        }
        long orderUserId = positiveId(
                command.orderUserId(),
                "订单用户编号不合法"
        );
        long villageId = positiveId(
                command.villageId(),
                "订单村庄编号不合法"
        );
        if (command.productIds() == null
                || command.productIds().stream().anyMatch(id ->
                id == null || id <= 0)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "订单商品范围不合法"
            );
        }
        ShareLinkRecord link = requireActiveLink(
                requiredText(command.shareCode(), "分享码", 64)
        );
        ShareTargetResolver.ShareTarget target = resolvePublic(
                link.getTargetType(),
                link.getTargetId()
        );
        if (!TARGET_PRODUCT.equals(link.getTargetType())) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "当前分享目标不能归因到商品订单"
            );
        }
        if (!link.getVillageId().equals(villageId)
                || !target.villageId().equals(villageId)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "分享来源与订单村庄不一致"
            );
        }
        if (!command.productIds().contains(target.targetId())) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "分享目标商品不在当前订单中"
            );
        }
        LocalDateTime attributedAt = now();
        ShareOrderAttributionRecord attribution =
                new ShareOrderAttributionRecord();
        attribution.setAttributionNo("SHA-" + UUID.randomUUID());
        attribution.setShareLinkId(link.getId());
        attribution.setShareCode(link.getShareCode());
        attribution.setSharerUserId(link.getSharerUserId());
        attribution.setOrderNo(orderNo);
        attribution.setOrderUserId(orderUserId);
        attribution.setVillageId(villageId);
        attribution.setTargetType(link.getTargetType());
        attribution.setTargetId(target.targetId());
        attribution.setTargetNo(target.targetNo());
        attribution.setSource(link.getSource());
        attribution.setAttributedAt(attributedAt);
        if (mapper.insertAttributionIgnore(attribution) == 1) {
            return new ShareAttributionResult(
                    toAttributionView(attribution),
                    true
            );
        }
        ShareOrderAttributionRecord raced =
                mapper.selectAttributionByOrderNo(orderNo);
        if (raced == null) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "订单归因记录写入失败"
            );
        }
        return new ShareAttributionResult(
                toAttributionView(raced),
                false
        );
    }

    private ShareLinkRecord requireLink(String shareCode) {
        ShareLinkRecord link = mapper.selectByCode(shareCode);
        if (link == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return link;
    }

    private ShareLinkRecord requireActiveLink(String shareCode) {
        ShareLinkRecord link = requireLink(shareCode);
        if (!"ACTIVE".equals(link.getStatus())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "分享链接已停用"
            );
        }
        return link;
    }

    private ShareTargetResolver.ShareTarget resolvePublic(
            String targetType,
            long targetId
    ) {
        ShareTargetResolver resolver = targetResolvers.get(targetType);
        if (resolver == null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "分享目标类型不合法"
            );
        }
        ShareTargetResolver.ShareTarget target =
                resolver.resolvePublic(targetId);
        if (target == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return target;
    }

    private void requireActiveUser(long userId) {
        if (userId <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "用户编号不合法");
        }
        IdentityUser user = identityProfileService.currentUser(userId);
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private void requireReadPermission(long operatorUserId) {
        if (!permissionService.permissionCodes(operatorUserId)
                .contains(READ_PERMISSION)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private ScopeSelection scopeSelection(long operatorUserId) {
        PermissionService.VillageAccessScope scope =
                permissionService.villageAccessScope(
                        operatorUserId,
                        READ_PERMISSION
                );
        return new ScopeSelection(
                scope.allVillages(),
                scope.allowedVillageIds()
        );
    }

    private String normalizeResolverType(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Share target resolver type is blank");
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeTargetType(String value) {
        String normalized = requiredText(value, "分享目标类型", 32)
                .toUpperCase(Locale.ROOT);
        if (!targetResolvers.containsKey(normalized)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "分享目标类型不合法"
            );
        }
        return normalized;
    }

    private String optionalTargetType(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return normalizeTargetType(value);
    }

    private String optionalStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!STATUSES.contains(normalized)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "分享状态不合法"
            );
        }
        return normalized;
    }

    private long positiveId(Long value, String message) {
        if (value == null || value <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return value;
    }

    private Long optionalPositiveId(Long value, String message) {
        if (value == null) {
            return null;
        }
        if (value <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return value;
    }

    private String requiredText(
            String value,
            String fieldName,
            int maxLength
    ) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    fieldName + "不能为空"
            );
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    fieldName + "过长"
            );
        }
        return normalized;
    }

    private PublicShareView toPublicView(ShareLinkRecord link) {
        return new PublicShareView(
                link.getShareCode(),
                link.getTargetType(),
                link.getTargetId(),
                link.getTargetNo(),
                link.getTargetName(),
                link.getVillageId(),
                link.getSource(),
                link.getStatus(),
                link.getCreatedAt()
        );
    }

    private PublicShareView toPublicView(
            ShareLinkRecord link,
            ShareTargetResolver.ShareTarget target
    ) {
        return new PublicShareView(
                link.getShareCode(),
                link.getTargetType(),
                target.targetId(),
                target.targetNo(),
                target.targetName(),
                target.villageId(),
                link.getSource(),
                link.getStatus(),
                link.getCreatedAt()
        );
    }

    private ShareStatusView toStatusView(ShareLinkRecord link) {
        return new ShareStatusView(
                link.getShareCode(),
                link.getStatus(),
                link.getDisabledAt()
        );
    }

    private AdminShareView toAdminView(ShareLinkRecord link) {
        return new AdminShareView(
                link.getShareCode(),
                link.getSharerUserId(),
                link.getTargetType(),
                link.getTargetId(),
                link.getTargetNo(),
                link.getTargetName(),
                link.getVillageId(),
                link.getSource(),
                link.getStatus(),
                link.getDisabledAt(),
                link.getCreatedAt(),
                link.getVisitCount(),
                link.getAttributionCount()
        );
    }

    private AdminVisitView toAdminVisit(ShareVisitRecord visit) {
        return new AdminVisitView(
                visit.getVisitNo(),
                visit.getVisitorUserId(),
                visit.getVisitedAt()
        );
    }

    private AdminAttributionView toAdminAttribution(
            ShareOrderAttributionRecord attribution
    ) {
        return new AdminAttributionView(
                attribution.getAttributionNo(),
                attribution.getOrderNo(),
                attribution.getOrderUserId(),
                attribution.getShareCode(),
                attribution.getSharerUserId(),
                attribution.getTargetType(),
                attribution.getTargetId(),
                attribution.getTargetNo(),
                attribution.getSource(),
                attribution.getAttributedAt()
        );
    }

    private AttributionView toAttributionView(
            ShareOrderAttributionRecord attribution
    ) {
        return new AttributionView(
                attribution.getAttributionNo(),
                attribution.getShareCode(),
                attribution.getOrderNo(),
                attribution.getOrderUserId(),
                attribution.getVillageId(),
                attribution.getTargetType(),
                attribution.getTargetId(),
                attribution.getTargetNo(),
                attribution.getSource(),
                attribution.getAttributedAt()
        );
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    public record VisitResult(
            String visitNo,
            String shareCode,
            Long visitorUserId,
            LocalDateTime visitedAt
    ) {
    }

    public record ShareStatusView(
            String shareCode,
            String status,
            LocalDateTime disabledAt
    ) {
    }

    public record PageResult<T>(
            long total,
            int page,
            int pageSize,
            List<T> items
    ) {
    }

    public record PublicShareView(
            String shareCode,
            String targetType,
            Long targetId,
            String targetNo,
            String targetName,
            Long villageId,
            String source,
            String status,
            LocalDateTime createdAt
    ) {
    }

    public record AdminShareView(
            String shareCode,
            Long sharerUserId,
            String targetType,
            Long targetId,
            String targetNo,
            String targetName,
            Long villageId,
            String source,
            String status,
            LocalDateTime disabledAt,
            LocalDateTime createdAt,
            long visitCount,
            long attributionCount
    ) {
    }

    public record AdminVisitView(
            String visitNo,
            Long visitorUserId,
            LocalDateTime visitedAt
    ) {
    }

    public record AdminAttributionView(
            String attributionNo,
            String orderNo,
            Long orderUserId,
            String shareCode,
            Long sharerUserId,
            String targetType,
            Long targetId,
            String targetNo,
            String source,
            LocalDateTime attributedAt
    ) {
    }

    public record AdminShareDetailView(
            AdminShareView share,
            List<AdminVisitView> visits,
            List<AdminAttributionView> attributions
    ) {
    }

    public record OrderAttributionCommand(
            String orderNo,
            long orderUserId,
            long villageId,
            String shareCode,
            List<Long> productIds
    ) {
    }

    public record AttributionView(
            String attributionNo,
            String shareCode,
            String orderNo,
            Long orderUserId,
            Long villageId,
            String targetType,
            Long targetId,
            String targetNo,
            String source,
            LocalDateTime attributedAt
    ) {
    }

    public record ShareAttributionResult(
            AttributionView attribution,
            boolean created
    ) {
    }

    private record ScopeSelection(
            boolean allVillages,
            List<Long> villageIds
    ) {
    }
}
