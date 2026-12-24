package com.yunshangdongshi.review.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.order.application.OrderService;
import com.yunshangdongshi.order.domain.OrderItemRecord;
import com.yunshangdongshi.order.domain.OrderRecord;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.product.application.ProductService;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.review.domain.ProductReviewRecord;
import com.yunshangdongshi.review.persistence.ReviewMapper;
import com.yunshangdongshi.system.application.FileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ReviewService {
    private final ReviewMapper mapper;
    private final OrderService orderService;
    private final ProductService productService;
    private final PermissionService permissionService;
    private final FileService fileService;
    private final ReviewContentScanner scanner;

    public ReviewService(
            ReviewMapper mapper,
            OrderService orderService,
            ProductService productService,
            PermissionService permissionService,
            FileService fileService,
            ReviewContentScanner scanner
    ) {
        this.mapper = mapper;
        this.orderService = orderService;
        this.productService = productService;
        this.permissionService = permissionService;
        this.fileService = fileService;
        this.scanner = scanner;
    }

    @Transactional
    public ProductReviewRecord create(
            long userId,
            String orderNo,
            long orderItemId,
            int rating,
            String content,
            List<String> imageFileNos
    ) {
        validateInput(userId, rating, content, imageFileNos);
        OrderRecord order = orderService.getForUser(userId, orderNo);
        if (!"DELIVERED".equals(order.getDeliveryStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "订单确认收货后才能评价");
        }
        OrderItemRecord item = orderService.getItem(orderNo, orderItemId);
        ReviewContentScanner.ScanResult scanResult = scanner.scan(content);
        if (scanResult == ReviewContentScanner.ScanResult.BLOCKED) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "评价包含明确违规内容，不能发布");
        }
        String status = scanResult == ReviewContentScanner.ScanResult.SUSPICIOUS
                ? "PENDING_REVIEW" : "PUBLISHED";
        ProductReviewRecord existing = mapper.selectByOrderItemId(orderItemId);
        long reviewId;
        if (existing != null) {
            if (!"DELETED".equals(existing.getStatus())) {
                throw new BusinessException(ErrorCode.CONFLICT, "同一订单明细不可重复评价");
            }
            if (mapper.republish(existing.getId(), rating, content, status) != 1) {
                throw new BusinessException(ErrorCode.CONFLICT, "评价重新发布失败");
            }
            mapper.deleteImages(existing.getId());
            insertImages(existing.getId(), imageFileNos);
            reviewId = existing.getId();
        } else {
            ProductRecord product = productService.getForOrder(item.getProductId());
            ProductReviewRecord review = new ProductReviewRecord();
            review.setOrderItemId(orderItemId);
            review.setProductId(item.getProductId());
            review.setUserId(userId);
            review.setVillageId(product.getVillageId());
            review.setRating(rating);
            review.setContent(content);
            review.setStatus(status);
            mapper.insert(review);
            insertImages(review.getId(), imageFileNos);
            reviewId = review.getId();
        }
        return enrich(mapper.selectById(reviewId));
    }

    @Transactional
    public ProductReviewRecord modify(
            long userId,
            long reviewId,
            int rating,
            String content,
            List<String> imageFileNos
    ) {
        validateInput(userId, rating, content, imageFileNos);
        ProductReviewRecord review = requireOwned(userId, reviewId);
        if (!"PUBLISHED".equals(review.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "当前评价状态不可修改");
        }
        if (review.getPublishedAt() == null
                || !review.getPublishedAt().plusMinutes(5).isAfter(mapper.currentTimestamp())) {
            throw new BusinessException(ErrorCode.CONFLICT, "评价发布超过 5 分钟，不能修改，请删除后重新发布");
        }
        if (scanner.scan(content) != ReviewContentScanner.ScanResult.PASS) {
            throw new BusinessException(ErrorCode.CONFLICT, "修改内容未通过内容检测，已保留原评价");
        }
        String oldImages = String.join(",", mapper.selectImages(reviewId));
        mapper.insertAudit(reviewId, "MODIFY", review.getContent(), review.getRating(), oldImages, userId, "评价修改");
        if (mapper.updateContent(reviewId, rating, content) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "评价修改失败");
        }
        mapper.deleteImages(reviewId);
        insertImages(reviewId, imageFileNos);
        return enrich(mapper.selectById(reviewId));
    }

    @Transactional
    public void delete(long userId, long reviewId) {
        ProductReviewRecord review = requireOwned(userId, reviewId);
        if ("DELETED".equals(review.getStatus())) {
            return;
        }
        String images = String.join(",", mapper.selectImages(reviewId));
        mapper.insertAudit(reviewId, "DELETE", review.getContent(), review.getRating(), images, userId, "用户删除评价");
        if (mapper.softDelete(reviewId, userId) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "评价删除失败");
        }
    }

    public List<ProductReviewRecord> listPublishedByProduct(long productId, int limit) {
        productService.getForOrder(productId);
        return enrichAll(mapper.listPublishedByProduct(productId, normalizeLimit(limit)));
    }

    public List<ProductReviewRecord> listMine(long userId, int limit) {
        return enrichAll(mapper.listByUser(userId, normalizeLimit(limit)));
    }

    public List<ProductReviewRecord> listForAdmin(long operatorUserId, long villageId, String status, int limit) {
        permissionService.requireAccess(operatorUserId, "review:manage", null, villageId, null);
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim();
        return enrichAll(mapper.listByVillage(villageId, normalizedStatus, normalizeLimit(limit)));
    }

    @Transactional
    public ProductReviewRecord moderate(long operatorUserId, long reviewId, String decision, String reason) {
        ProductReviewRecord review = mapper.selectById(reviewId);
        if (review == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        permissionService.requireAccess(operatorUserId, "review:manage", null, review.getVillageId(), null);
        if (!"PENDING_REVIEW".equals(review.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "评价当前状态不可审核");
        }
        String normalizedReason = reason == null ? null : reason.trim();
        String images = String.join(",", mapper.selectImages(reviewId));
        if ("APPROVE".equals(decision)) {
            if (mapper.approve(reviewId, operatorUserId, normalizedReason) != 1) {
                throw new BusinessException(ErrorCode.CONFLICT, "评价审核状态更新失败");
            }
            mapper.insertAudit(reviewId, "MODERATE_APPROVE", review.getContent(), review.getRating(),
                    images, operatorUserId, normalizedReason);
        } else if ("REJECT".equals(decision)) {
            if (normalizedReason == null || normalizedReason.isBlank()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "拒绝评价必须填写原因");
            }
            if (mapper.reject(reviewId, operatorUserId, normalizedReason) != 1) {
                throw new BusinessException(ErrorCode.CONFLICT, "评价审核状态更新失败");
            }
            mapper.insertAudit(reviewId, "MODERATE_REJECT", review.getContent(), review.getRating(),
                    images, operatorUserId, normalizedReason);
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "审核结果不合法");
        }
        return enrich(mapper.selectById(reviewId));
    }

    private ProductReviewRecord requireOwned(long userId, long reviewId) {
        ProductReviewRecord review = mapper.selectById(reviewId);
        if (review == null || review.getUserId() == null || review.getUserId() != userId) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return review;
    }

    private void validateInput(long userId, int rating, String content, List<String> imageFileNos) {
        if (rating < 1 || rating > 5) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "评分必须在 1 到 5 之间");
        }
        if (content == null || content.isBlank() || content.length() > 2000) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "评价内容不合法");
        }
        List<String> images = imageFileNos == null ? List.of() : imageFileNos;
        if (images.size() > 4) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "评价图片最多 4 张");
        }
        Set<String> unique = new HashSet<>();
        for (String fileNo : images) {
            if (fileNo == null || fileNo.isBlank() || !unique.add(fileNo)) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "评价图片不合法");
            }
        }
        for (String fileNo : images) {
            fileService.requireOwnedImage(userId, fileNo);
        }
    }

    private void insertImages(long reviewId, List<String> imageFileNos) {
        if (imageFileNos == null) {
            return;
        }
        for (int index = 0; index < imageFileNos.size(); index++) {
            mapper.insertImage(reviewId, imageFileNos.get(index), index);
        }
    }

    private ProductReviewRecord enrich(ProductReviewRecord record) {
        if (record != null) {
            record.setImageFileNos(mapper.selectImages(record.getId()));
        }
        return record;
    }

    private List<ProductReviewRecord> enrichAll(List<ProductReviewRecord> records) {
        records.forEach(this::enrich);
        return records;
    }

    private int normalizeLimit(int limit) {
        return Math.min(Math.max(limit, 1), 100);
    }
}
