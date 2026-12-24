package com.yunshangdongshi.product.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.product.persistence.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class ProductService {
    private final ProductMapper mapper;
    private final PermissionService permissionService;

    public ProductService(ProductMapper mapper, PermissionService permissionService) {
        this.mapper = mapper;
        this.permissionService = permissionService;
    }

    public List<ProductRecord> listOnSale(long villageId) {
        return mapper.selectOnSale(villageId);
    }

    public ProductRecord getForOrder(long productId) {
        ProductRecord product = mapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return product;
    }

    @Transactional
    public ProductRecord create(long userId, ProductRecord input) {
        permissionService.requireAccess(userId, "product:manage", null, input.getVillageId(), null);
        validateProduct(input);
        input.setProductNo("PRD-" + UUID.randomUUID());
        input.setCreatedBy(userId);
        mapper.insert(input);
        return input;
    }

    @Transactional
    public void publish(long userId, long productId) {
        ProductRecord product = getForOrder(productId);
        permissionService.requireAccess(
                userId, "product:manage", null, product.getVillageId(), null
        );
        validateProduct(product);
        if (product.getName().contains("违禁")) {
            mapper.updateStatus(productId, "REJECTED");
            throw new BusinessException(ErrorCode.CONFLICT, "商品包含明确违规内容");
        }
        mapper.updateStatus(productId, "ON_SALE");
    }

    @Transactional
    public void favorite(long userId, long productId) {
        ProductRecord product = getForOrder(productId);
        if (!"ON_SALE".equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品当前不可收藏购买");
        }
        mapper.favorite(userId, productId);
    }

    private void validateProduct(ProductRecord product) {
        if (product.getVillageId() == null || product.getCategoryId() == null
                || product.getName() == null || product.getName().isBlank()
                || product.getOrigin() == null || product.getOrigin().isBlank()
                || product.getUnit() == null || product.getUnit().isBlank()
                || product.getSalePrice() == null
                || product.getSalePrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商品必填信息或价格不合法");
        }
    }
}
