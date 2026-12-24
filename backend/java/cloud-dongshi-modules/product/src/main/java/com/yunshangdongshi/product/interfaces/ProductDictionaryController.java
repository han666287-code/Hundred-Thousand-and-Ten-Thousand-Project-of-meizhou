package com.yunshangdongshi.product.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.product.application.ProductDictionaryService;
import com.yunshangdongshi.product.domain.ProductCategoryRecord;
import com.yunshangdongshi.product.domain.ProductTagRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products/dictionaries")
public class ProductDictionaryController {
    private final ProductDictionaryService service;

    public ProductDictionaryController(ProductDictionaryService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public ApiResponse<List<ProductCategoryRecord>> categories() {
        return ApiResponse.success(service.listCategories(), RequestContext.currentRequestId());
    }

    @PostMapping("/categories")
    public ApiResponse<ProductCategoryRecord> createCategory(
            Authentication auth,
            @RequestBody CategoryRequest request
    ) {
        return ApiResponse.success(service.createCategory(
                Long.parseLong(auth.getName()), request.categoryCode(),
                request.categoryName(), request.sortOrder(), request.parentId()
        ), RequestContext.currentRequestId());
    }

    @PutMapping("/categories/{id}")
    public ApiResponse<ProductCategoryRecord> updateCategory(
            Authentication auth,
            @PathVariable long id,
            @RequestBody CategoryRequest request
    ) {
        return ApiResponse.success(service.updateCategory(
                Long.parseLong(auth.getName()), id, request.categoryName(),
                request.sortOrder(), request.status(), request.parentId()
        ), RequestContext.currentRequestId());
    }

    @GetMapping("/tags")
    public ApiResponse<List<ProductTagRecord>> tags() {
        return ApiResponse.success(service.listTags(), RequestContext.currentRequestId());
    }

    @PostMapping("/tags")
    public ApiResponse<ProductTagRecord> createTag(
            Authentication auth,
            @RequestBody TagRequest request
    ) {
        return ApiResponse.success(service.createTag(
                Long.parseLong(auth.getName()), request.tagCode(),
                request.tagName(), request.sortOrder()
        ), RequestContext.currentRequestId());
    }

    @PutMapping("/tags/{id}")
    public ApiResponse<ProductTagRecord> updateTag(
            Authentication auth,
            @PathVariable long id,
            @RequestBody TagRequest request
    ) {
        return ApiResponse.success(service.updateTag(
                Long.parseLong(auth.getName()), id,
                request.tagName(), request.sortOrder(), request.status()
        ), RequestContext.currentRequestId());
    }

    public record CategoryRequest(
            String categoryCode,
            String categoryName,
            Integer sortOrder,
            Long parentId,
            String status
    ) {
    }

    public record TagRequest(
            String tagCode,
            String tagName,
            Integer sortOrder,
            String status
    ) {
    }
}
