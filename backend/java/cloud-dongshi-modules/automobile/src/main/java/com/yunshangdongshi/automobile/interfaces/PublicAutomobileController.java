package com.yunshangdongshi.automobile.interfaces;

import com.yunshangdongshi.automobile.application.AutomobileCatalogService;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.BrandView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.ModelDetailView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.ModelSummaryView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.PageResult;
import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/automobile")
public class PublicAutomobileController {
    private final AutomobileCatalogService service;

    public PublicAutomobileController(AutomobileCatalogService service) {
        this.service = service;
    }

    @GetMapping("/brands")
    public ApiResponse<List<BrandView>> brands() {
        return ApiResponse.success(service.listPublicBrands(), RequestContext.currentRequestId());
    }

    @GetMapping("/categories")
    public ApiResponse<List<String>> categories() {
        return ApiResponse.success(service.listPublicCategories(), RequestContext.currentRequestId());
    }

    @GetMapping("/models")
    public ApiResponse<PageResult<ModelSummaryView>> models(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listPublicModels(keyword, brandId, categoryCode, page, pageSize),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/models/{modelNo}")
    public ApiResponse<ModelDetailView> model(@PathVariable String modelNo) {
        return ApiResponse.success(
                service.getPublicModel(modelNo),
                RequestContext.currentRequestId()
        );
    }
}
