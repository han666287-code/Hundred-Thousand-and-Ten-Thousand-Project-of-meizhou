package com.yunshangdongshi.product.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.product.domain.ProductMediaRecord;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.product.persistence.ProductAssetMapper;
import com.yunshangdongshi.product.persistence.ProductMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class ProductAdministrationService {
    private static final Set<String> STATUSES = Set.of(
            "DRAFT", "SCHEDULED", "ON_SALE", "PENDING_REVIEW", "REJECTED", "SUSPENDED"
    );

    private final ProductMapper mapper;
    private final ProductAssetMapper assetMapper;
    private final PermissionService permissionService;

    public ProductAdministrationService(
            ProductMapper mapper,
            ProductAssetMapper assetMapper,
            PermissionService permissionService
    ) {
        this.mapper = mapper;
        this.assetMapper = assetMapper;
        this.permissionService = permissionService;
    }

    public List<ProductRecord> listForAdmin(
            long operatorUserId,
            Long villageId,
            String status,
            Integer limit
    ) {
        boolean allowed = permissionService.canAccess(
                operatorUserId, "product:moderation:review", null, villageId, null
        ) || permissionService.canAccess(
                operatorUserId, "product:manage", null, villageId, null
        );
        if (!allowed) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        String normalizedStatus = normalizeStatus(status);
        int normalizedLimit = limit == null ? 100 : Math.min(Math.max(limit, 1), 200);
        List<ProductRecord> products = mapper.selectForAdmin(villageId, normalizedStatus, normalizedLimit);
        for (ProductRecord product : products) {
            product.setTagIds(mapper.selectTagIds(product.getId()));
            product.setMediaFileNos(assetMapper.listMedia(product.getId()).stream()
                    .map(ProductMediaRecord::getFileNo)
                    .toList());
        }
        return products;
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim();
        if (!STATUSES.contains(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商品状态筛选值不合法");
        }
        return normalized;
    }
}
