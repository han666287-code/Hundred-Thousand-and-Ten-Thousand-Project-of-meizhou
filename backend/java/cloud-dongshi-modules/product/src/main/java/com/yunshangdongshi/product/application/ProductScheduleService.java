package com.yunshangdongshi.product.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.product.persistence.ProductMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ProductScheduleService {
    private static final Logger log = LoggerFactory.getLogger(ProductScheduleService.class);

    private final ProductMapper mapper;
    private final PermissionService permissionService;
    private final ProductPublicationService publicationService;
    private final AuditService auditService;

    public ProductScheduleService(
            ProductMapper mapper,
            PermissionService permissionService,
            ProductPublicationService publicationService,
            AuditService auditService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.publicationService = publicationService;
        this.auditService = auditService;
    }

    @Transactional
    public ProductRecord configure(
            long operatorUserId,
            long productId,
            Instant scheduledOnAt,
            Instant scheduledOffAt
    ) {
        ProductRecord product = requireProduct(productId);
        permissionService.requireAccess(operatorUserId, "product:manage", null, product.getVillageId(), null);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime on = toUtc(scheduledOnAt);
        LocalDateTime off = toUtc(scheduledOffAt);
        validateSchedule(product, on, off, now);

        String targetStatus = targetStatus(product.getStatus(), on);
        if (mapper.updateSchedule(
                productId, targetStatus, on, off,
                on == null && off == null ? null : operatorUserId,
                product.getStatus()
        ) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品定时状态更新失败");
        }
        auditService.record(
                operatorUserId, null, product.getVillageId(), "PRODUCT", "PRODUCT_SCHEDULE_CONFIGURE",
                "PRODUCT", String.valueOf(productId), "SUCCESS", scheduleReason(on, off)
        );
        return requireProduct(productId);
    }

    public int processDue(LocalDateTime now) {
        int processed = processDueScheduledOff(now);
        processed += processDueScheduledOn(now);
        return processed;
    }

    private int processDueScheduledOff(LocalDateTime now) {
        int processed = 0;
        for (Long productId : mapper.selectDueScheduledOff(now, 200)) {
            try {
                ProductRecord product = requireProduct(productId);
                publicationService.scheduledOff(actorFor(product), productId, now);
                processed++;
            } catch (RuntimeException exception) {
                log.warn("Scheduled product off-shelf skipped, productId={}: {}",
                        productId, exception.getMessage());
            }
        }
        return processed;
    }

    private int processDueScheduledOn(LocalDateTime now) {
        int processed = 0;
        for (Long productId : mapper.selectDueScheduledOn(now, 200)) {
            try {
                ProductRecord product = requireProduct(productId);
                publicationService.publishScheduled(actorFor(product), productId, now);
                processed++;
            } catch (RuntimeException exception) {
                log.warn("Scheduled product publication skipped, productId={}: {}",
                        productId, exception.getMessage());
            }
        }
        return processed;
    }

    private void validateSchedule(
            ProductRecord product,
            LocalDateTime on,
            LocalDateTime off,
            LocalDateTime now
    ) {
        if (on != null && !on.isAfter(now)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "定时上架时间必须晚于当前时间");
        }
        if (off != null && !off.isAfter(now)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "定时下架时间必须晚于当前时间");
        }
        if (on != null && off != null && !off.isAfter(on)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "定时下架时间必须晚于定时上架时间");
        }
        if (on != null && !List.of("DRAFT", "SCHEDULED", "REJECTED")
                .contains(product.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品当前状态不能设置定时上架");
        }
        if (off != null && on == null && !"ON_SALE".equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "未在售商品需同时设置定时上架");
        }
        if (off == null && on == null && "ON_SALE".equals(product.getStatus())) {
            return;
        }
    }

    private String targetStatus(String currentStatus, LocalDateTime scheduledOnAt) {
        if (scheduledOnAt != null) {
            return "SCHEDULED";
        }
        return "SCHEDULED".equals(currentStatus) ? "DRAFT" : currentStatus;
    }

    private LocalDateTime toUtc(Instant instant) {
        return instant == null
                ? null
                : LocalDateTime.ofInstant(instant.truncatedTo(ChronoUnit.MILLIS), ZoneOffset.UTC);
    }

    private long actorFor(ProductRecord product) {
        return product.getScheduledBy() == null ? product.getCreatedBy() : product.getScheduledBy();
    }

    private ProductRecord requireProduct(long productId) {
        ProductRecord product = mapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return product;
    }

    private String scheduleReason(LocalDateTime on, LocalDateTime off) {
        if (on == null && off == null) {
            return "清除定时计划";
        }
        return "定时上架=" + (on == null ? "未设置" : on)
                + "；定时下架=" + (off == null ? "未设置" : off);
    }
}
