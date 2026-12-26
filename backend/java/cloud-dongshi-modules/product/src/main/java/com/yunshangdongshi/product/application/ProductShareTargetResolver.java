package com.yunshangdongshi.product.application;

import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.system.application.ShareTargetResolver;
import org.springframework.stereotype.Component;

@Component
public class ProductShareTargetResolver implements ShareTargetResolver {
    public static final String TARGET_TYPE = "PRODUCT";

    private final ProductService productService;

    public ProductShareTargetResolver(ProductService productService) {
        this.productService = productService;
    }

    @Override
    public String targetType() {
        return TARGET_TYPE;
    }

    @Override
    public ShareTarget resolvePublic(long targetId) {
        ProductRecord product =
                productService.getPublicShareTarget(targetId);
        return new ShareTarget(
                product.getId(),
                product.getProductNo(),
                product.getName(),
                product.getVillageId()
        );
    }
}
