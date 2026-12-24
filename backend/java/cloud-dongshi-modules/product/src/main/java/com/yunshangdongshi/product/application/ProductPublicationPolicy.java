package com.yunshangdongshi.product.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.product.domain.ProductCategoryRecord;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.product.domain.ProductTagRecord;
import com.yunshangdongshi.product.persistence.ProductAssetMapper;
import com.yunshangdongshi.product.persistence.ProductDictionaryMapper;
import com.yunshangdongshi.product.persistence.ProductMapper;
import com.yunshangdongshi.system.application.SensitiveWordService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProductPublicationPolicy {
    private final ProductMapper productMapper;
    private final ProductAssetMapper assetMapper;
    private final ProductDictionaryMapper dictionaryMapper;
    private final SensitiveWordService sensitiveWordService;

    public ProductPublicationPolicy(
            ProductMapper productMapper,
            ProductAssetMapper assetMapper,
            ProductDictionaryMapper dictionaryMapper,
            SensitiveWordService sensitiveWordService
    ) {
        this.productMapper = productMapper;
        this.assetMapper = assetMapper;
        this.dictionaryMapper = dictionaryMapper;
        this.sensitiveWordService = sensitiveWordService;
    }

    public void validate(ProductRecord product) {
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
        List<Long> tagIds = product.getId() == null
                ? product.getTagIds()
                : productMapper.selectTagIds(product.getId());
        if (tagIds != null) {
            Set<Long> seen = new HashSet<>();
            for (Long tagId : tagIds) {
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

    public PublicationAssessment assess(ProductRecord product) {
        validate(product);
        String text = String.join(" ",
                product.getName() == null ? "" : product.getName(),
                product.getSubtitle() == null ? "" : product.getSubtitle(),
                product.getDescription() == null ? "" : product.getDescription());
        String scanResult = sensitiveWordService.evaluate(text);
        if ("BLOCKED".equals(scanResult)) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品包含明确违规内容");
        }
        if (product.getId() == null || assetMapper.countMedia(product.getId()) == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商品至少需要一张图片才能发布");
        }
        return "SUSPICIOUS".equals(scanResult)
                ? PublicationAssessment.SUSPICIOUS
                : PublicationAssessment.PASS;
    }

    public enum PublicationAssessment {
        PASS,
        SUSPICIOUS
    }
}
