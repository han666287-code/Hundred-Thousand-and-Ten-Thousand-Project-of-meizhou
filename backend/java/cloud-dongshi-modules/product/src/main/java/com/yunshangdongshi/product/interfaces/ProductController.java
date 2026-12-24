package com.yunshangdongshi.product.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.product.application.ProductService;
import com.yunshangdongshi.product.domain.ProductRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<ProductRecord>> list(@RequestParam long villageId) {
        return ApiResponse.success(service.listOnSale(villageId), RequestContext.currentRequestId());
    }

    @PostMapping
    public ApiResponse<ProductRecord> create(
            Authentication authentication,
            @Valid @RequestBody ProductRequest request
    ) {
        ProductRecord product = new ProductRecord();
        product.setVillageId(request.villageId());
        product.setCategoryId(request.categoryId());
        product.setName(request.name());
        product.setSubtitle(request.subtitle());
        product.setDescription(request.description());
        product.setOrigin(request.origin());
        product.setPackageDescription(request.packageDescription());
        product.setSalePrice(request.salePrice());
        product.setUnit(request.unit());
        product.setStockQuantity(request.stockQuantity());
        product.setPurchaseLimit(request.purchaseLimit());
        product.setTagIds(request.tagIds());
        return ApiResponse.success(
                service.create(Long.parseLong(authentication.getName()), product),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{productId}/publish")
    public ApiResponse<Void> publish(Authentication authentication, @PathVariable long productId) {
        service.publish(Long.parseLong(authentication.getName()), productId);
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/{productId}/favorite")
    public ApiResponse<Void> favorite(Authentication authentication, @PathVariable long productId) {
        service.favorite(Long.parseLong(authentication.getName()), productId);
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    public record ProductRequest(
            @NotNull Long villageId,
            @NotNull Long categoryId,
            @NotBlank String name,
            String subtitle,
            String description,
            @NotBlank String origin,
            String packageDescription,
            @NotNull @DecimalMin("0.01") BigDecimal salePrice,
            @NotBlank String unit,
            @NotNull Integer stockQuantity,
            Integer purchaseLimit,
            java.util.List<Long> tagIds
    ) {
    }
}

