package com.yunshangdongshi.product.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.product.persistence.ProductMapper;
import com.yunshangdongshi.product.application.ProductPublicationPolicy.PublicationAssessment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Set;

@Service
public class ProductPublicationService {
    private static final Set<String> PUBLISHABLE_STATUSES = Set.of("DRAFT", "SCHEDULED", "REJECTED");

    private final ProductMapper mapper;
    private final ProductPublicationPolicy policy;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public ProductPublicationService(
            ProductMapper mapper,
            ProductPublicationPolicy policy,
            PermissionService permissionService,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.policy = policy;
        this.permissionService = permissionService;
        this.auditService = auditService;
    }

    @Transactional
    public ProductRecord publish(long userId, long productId) {
        ProductRecord product = requireProduct(productId);
        permissionService.requireAccess(userId, "product:manage", null, product.getVillageId(), null);
        if (!PUBLISHABLE_STATUSES.contains(product.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品当前状态不能由普通发布接口上架");
        }
        return publishCurrent(product, userId, "PRODUCT_PUBLISH");
    }

    @Transactional
    public ProductRecord publishScheduled(long userId, long productId, LocalDateTime now) {
        ProductRecord product = requireProduct(productId);
        permissionService.requireAccess(userId, "product:manage", null, product.getVillageId(), null);
        if (!"SCHEDULED".equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品当前不可执行定时上架");
        }
        PublicationAssessment assessment = policy.assess(product);
        if (assessment == PublicationAssessment.SUSPICIOUS) {
            moveToPendingReview(product, "定时上架检测为疑似违规内容");
            audit(userId, product, "PRODUCT_SCHEDULE_ON_REVIEW", "定时上架内容需人工确认");
            return requireProduct(productId);
        }
        if (mapper.updatePublished(productId, "SCHEDULED", now) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品定时上架状态更新失败");
        }
        audit(userId, product, "PRODUCT_SCHEDULE_ON", "定时上架");
        return requireProduct(productId);
    }

    @Transactional
    public ProductRecord scheduledOff(long userId, long productId, LocalDateTime now) {
        ProductRecord product = requireProduct(productId);
        permissionService.requireAccess(userId, "product:manage", null, product.getVillageId(), null);
        if (!"ON_SALE".equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品当前不可执行定时下架");
        }
        if (mapper.applyScheduledOff(productId, now) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品定时下架状态更新失败");
        }
        audit(userId, product, "PRODUCT_SCHEDULE_OFF", "定时下架");
        return requireProduct(productId);
    }

    @Transactional
    public ProductRecord moderate(long operatorUserId, long productId, String decision, String reason) {
        ProductRecord product = requireProduct(productId);
        permissionService.requireAccess(
                operatorUserId, "product:moderation:review", null, product.getVillageId(), null
        );
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        String normalizedReason = normalizeReason(reason);
        if ("APPROVE".equals(decision)) {
            if (!"PENDING_REVIEW".equals(product.getStatus())) {
                throw new BusinessException(ErrorCode.CONFLICT, "商品当前状态不可审核");
            }
            policy.assess(product);
            if (mapper.approveModeration(productId, normalizedReason, operatorUserId, now) != 1) {
                throw new BusinessException(ErrorCode.CONFLICT, "商品审核状态更新失败");
            }
            audit(operatorUserId, product, "PRODUCT_MODERATION_APPROVE", normalizedReason);
            return requireProduct(productId);
        }
        if ("REJECT".equals(decision)) {
            if (!"PENDING_REVIEW".equals(product.getStatus())) {
                throw new BusinessException(ErrorCode.CONFLICT, "商品当前状态不可审核");
            }
            requireReason(normalizedReason, "拒绝商品必须填写原因");
            updateModerationStatus(
                    product, "REJECTED", normalizedReason, operatorUserId, now, "PRODUCT_MODERATION_REJECT"
            );
            return requireProduct(productId);
        }
        if ("SUSPEND".equals(decision)) {
            if (!"ON_SALE".equals(product.getStatus())) {
                throw new BusinessException(ErrorCode.CONFLICT, "只有在售商品可以监督下架");
            }
            requireReason(normalizedReason, "监督下架必须填写原因");
            updateModerationStatus(
                    product, "SUSPENDED", normalizedReason, operatorUserId, now, "PRODUCT_MODERATION_SUSPEND"
            );
            return requireProduct(productId);
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "审核结果不合法");
    }

    private ProductRecord publishCurrent(ProductRecord product, long userId, String action) {
        PublicationAssessment assessment = policy.assess(product);
        if (assessment == PublicationAssessment.SUSPICIOUS) {
            moveToPendingReview(product, "发布检测为疑似违规内容");
            audit(userId, product, "PRODUCT_PUBLISH_REVIEW", "内容检测为疑似违规");
            return requireProduct(product.getId());
        }
        if (mapper.updatePublished(product.getId(), product.getStatus(), LocalDateTime.now(ZoneOffset.UTC)) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品发布状态更新失败");
        }
        audit(userId, product, action, null);
        return requireProduct(product.getId());
    }

    private void moveToPendingReview(ProductRecord product, String reason) {
        if (mapper.moveToReview(product.getId(), product.getStatus(), reason) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品疑似审核状态更新失败");
        }
    }

    private void updateModerationStatus(
            ProductRecord product,
            String status,
            String reason,
            long operatorUserId,
            LocalDateTime now,
            String action
    ) {
        if (mapper.updateModerationStatus(
                product.getId(), status, reason, operatorUserId, now, product.getStatus()
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品审核状态更新失败");
        }
        audit(operatorUserId, product, action, reason);
    }

    private ProductRecord requireProduct(long productId) {
        ProductRecord product = mapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return product;
    }

    private void audit(long operatorUserId, ProductRecord product, String action, String reason) {
        auditService.record(
                operatorUserId, null, product.getVillageId(), "PRODUCT", action,
                "PRODUCT", String.valueOf(product.getId()), "SUCCESS", reason
        );
    }

    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        String normalized = reason.trim();
        return normalized.length() > 500 ? normalized.substring(0, 500) : normalized;
    }

    private void requireReason(String reason, String message) {
        if (reason == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
    }
}
