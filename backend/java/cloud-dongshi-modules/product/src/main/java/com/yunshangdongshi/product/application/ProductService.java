package com.yunshangdongshi.product.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.product.domain.ProductCategoryRecord;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.product.domain.ProductTagRecord;
import com.yunshangdongshi.product.persistence.ProductDictionaryMapper;
import com.yunshangdongshi.product.persistence.ProductMapper;
import com.yunshangdongshi.system.application.SensitiveWordService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ProductService {
    private final ProductMapper mapper;
    private final PermissionService permissionService;
    private final ProductDictionaryMapper dictionaryMapper;
    private final SensitiveWordService sensitiveWordService;

    public ProductService(
            ProductMapper mapper,
            PermissionService permissionService,
            ProductDictionaryMapper dictionaryMapper,
            SensitiveWordService sensitiveWordService
    ) {
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.dictionaryMapper = dictionaryMapper;
        this.sensitiveWordService = sensitiveWordService;
    }

    public List<ProductRecord> listOnSale(long villageId) {
        List<ProductRecord> products = mapper.selectOnSale(villageId);
        for (ProductRecord product : products) {
            product.setTagIds(mapper.selectTagIds(product.getId()));
        }
        return products;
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
        if (input.getTagIds() != null) {
            for (Long tagId : input.getTagIds()) {
                mapper.insertTagRelation(input.getId(), tagId);
            }
        }
        return input;
    }

    @Transactional
    public void publish(long userId, long productId) {
        ProductRecord product = getForOrder(productId);
        permissionService.requireAccess(
                userId, "product:manage", null, product.getVillageId(), null
        );
        validateProduct(product);
        String text = String.join(" ",
                product.getName() == null ? "" : product.getName(),
                product.getSubtitle() == null ? "" : product.getSubtitle(),
                product.getDescription() == null ? "" : product.getDescription());
        String scanResult = sensitiveWordService.evaluate(text);
        if ("BLOCKED".equals(scanResult)) {
            mapper.updateStatus(productId, "REJECTED");
            throw new BusinessException(ErrorCode.CONFLICT, "商品包含明确违规内容");
        }
        if ("SUSPICIOUS".equals(scanResult)) {
            mapper.updateStatus(productId, "PENDING_REVIEW");
            return;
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
        ProductCategoryRecord category = dictionaryMapper.selectCategory(product.getCategoryId());
        if (category == null || !"ACTIVE".equals(category.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商品分类不存在或已停用");
        }
        if (product.getTagIds() != null) {
            Set<Long> seen = new HashSet<>();
            for (Long tagId : product.getTagIds()) {
                if (tagId == null || !seen.add(tagId)) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "商品标签不合法");
                }
                ProductTagRecord tag = dictionaryMapper.selectTag(tagId);
                if (tag == null || !"ACTIVE".equals(tag.getStatus())) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "商品标签不存在或已停用");
                }
            }
        }
    }
}
