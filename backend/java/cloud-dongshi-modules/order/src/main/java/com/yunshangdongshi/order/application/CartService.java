package com.yunshangdongshi.order.application;

import com.yunshangdongshi.order.domain.CartItemRecord;
import com.yunshangdongshi.order.persistence.CartMapper;
import com.yunshangdongshi.product.application.ProductService;
import com.yunshangdongshi.product.domain.ProductRecord;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CartService {
    private final CartMapper mapper;
    private final ProductService productService;

    public CartService(CartMapper mapper, ProductService productService) {
        this.mapper = mapper;
        this.productService = productService;
    }

    public List<CartItemRecord> list(long userId, long villageId) {
        return mapper.list(userId, villageId);
    }

    public void add(long userId, long villageId, long productId, int quantity) {
        ProductRecord product = productService.getForOrder(productId);
        if (!"ON_SALE".equals(product.getStatus()) || product.getVillageId() != villageId) {
            throw new BusinessException(ErrorCode.CONFLICT, "商品不可加入当前村购物车");
        }
        if (quantity <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "数量不合法");
        }
        mapper.add(userId, villageId, productId, quantity);
    }

    public void delete(long userId, long itemId) {
        if (mapper.delete(itemId, userId) != 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
    }
}
