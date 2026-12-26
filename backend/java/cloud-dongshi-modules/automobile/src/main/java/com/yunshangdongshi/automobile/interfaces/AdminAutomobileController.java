package com.yunshangdongshi.automobile.interfaces;

import com.yunshangdongshi.automobile.application.AutomobileCatalogService;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.BrandView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.ColorView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.ModelDetailView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.ModelImageView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.ModelSummaryView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.PageResult;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.PriceView;
import com.yunshangdongshi.automobile.application.AutomobileCatalogService.VersionView;
import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/automobile")
public class AdminAutomobileController {
    private final AutomobileCatalogService service;

    public AdminAutomobileController(AutomobileCatalogService service) {
        this.service = service;
    }

    @GetMapping("/brands")
    public ApiResponse<List<BrandView>> brands(Authentication auth) {
        return ApiResponse.success(
                service.listAdminBrands(userId(auth)),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/brands")
    public ApiResponse<BrandView> createBrand(
            Authentication auth,
            @Valid @RequestBody BrandRequest request
    ) {
        return ApiResponse.success(
                service.createBrand(
                        userId(auth),
                        new AutomobileCatalogService.BrandCommand(
                                request.brandName(), request.sortOrder(), request.status()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/brands/{brandNo}")
    public ApiResponse<BrandView> updateBrand(
            Authentication auth,
            @PathVariable String brandNo,
            @Valid @RequestBody BrandRequest request
    ) {
        return ApiResponse.success(
                service.updateBrand(
                        userId(auth),
                        brandNo,
                        new AutomobileCatalogService.BrandCommand(
                                request.brandName(), request.sortOrder(), request.status()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/models")
    public ApiResponse<PageResult<ModelSummaryView>> models(
            Authentication auth,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listAdminModels(
                        userId(auth), keyword, brandId, categoryCode, status, page, pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/models/{modelNo}")
    public ApiResponse<ModelDetailView> model(
            Authentication auth,
            @PathVariable String modelNo
    ) {
        return ApiResponse.success(
                service.getAdminModel(userId(auth), modelNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/models")
    public ApiResponse<ModelDetailView> createModel(
            Authentication auth,
            @Valid @RequestBody ModelRequest request
    ) {
        return ApiResponse.success(
                service.createModel(
                        userId(auth),
                        new AutomobileCatalogService.ModelCommand(
                                request.brandId(),
                                request.categoryCode(),
                                request.modelName(),
                                request.summary(),
                                request.description(),
                                request.parametersJson(),
                                request.sortOrder()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/models/{modelNo}")
    public ApiResponse<ModelDetailView> updateModel(
            Authentication auth,
            @PathVariable String modelNo,
            @Valid @RequestBody ModelRequest request
    ) {
        return ApiResponse.success(
                service.updateModel(
                        userId(auth),
                        modelNo,
                        new AutomobileCatalogService.ModelCommand(
                                request.brandId(),
                                request.categoryCode(),
                                request.modelName(),
                                request.summary(),
                                request.description(),
                                request.parametersJson(),
                                request.sortOrder()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/models/{modelNo}/media")
    public ApiResponse<List<ModelImageView>> replaceMedia(
            Authentication auth,
            @PathVariable String modelNo,
            @RequestBody MediaRequest request
    ) {
        return ApiResponse.success(
                service.replaceMedia(userId(auth), modelNo, request.fileNos()),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/models/{modelNo}/colors")
    public ApiResponse<ColorView> addColor(
            Authentication auth,
            @PathVariable String modelNo,
            @Valid @RequestBody ColorRequest request
    ) {
        return ApiResponse.success(
                service.addColor(
                        userId(auth),
                        modelNo,
                        new AutomobileCatalogService.ColorCommand(
                                request.colorName(), request.colorHex(),
                                request.sortOrder(), request.status()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/models/{modelNo}/colors/{colorId}")
    public ApiResponse<ColorView> updateColor(
            Authentication auth,
            @PathVariable String modelNo,
            @PathVariable long colorId,
            @Valid @RequestBody ColorRequest request
    ) {
        return ApiResponse.success(
                service.updateColor(
                        userId(auth),
                        modelNo,
                        colorId,
                        new AutomobileCatalogService.ColorCommand(
                                request.colorName(), request.colorHex(),
                                request.sortOrder(), request.status()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/models/{modelNo}/versions")
    public ApiResponse<VersionView> addVersion(
            Authentication auth,
            @PathVariable String modelNo,
            @Valid @RequestBody VersionRequest request
    ) {
        return ApiResponse.success(
                service.addVersion(
                        userId(auth),
                        modelNo,
                        new AutomobileCatalogService.VersionCommand(
                                request.versionName(), request.versionYear(),
                                request.sortOrder(), request.status()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/models/{modelNo}/versions/{versionId}")
    public ApiResponse<VersionView> updateVersion(
            Authentication auth,
            @PathVariable String modelNo,
            @PathVariable long versionId,
            @Valid @RequestBody VersionRequest request
    ) {
        return ApiResponse.success(
                service.updateVersion(
                        userId(auth),
                        modelNo,
                        versionId,
                        new AutomobileCatalogService.VersionCommand(
                                request.versionName(), request.versionYear(),
                                request.sortOrder(), request.status()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/models/{modelNo}/prices")
    public ApiResponse<List<PriceView>> prices(
            Authentication auth,
            @PathVariable String modelNo
    ) {
        return ApiResponse.success(
                service.listPrices(userId(auth), modelNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/models/{modelNo}/prices")
    public ApiResponse<PriceView> recordPrice(
            Authentication auth,
            @PathVariable String modelNo,
            @Valid @RequestBody PriceRequest request
    ) {
        return ApiResponse.success(
                service.recordPrice(
                        userId(auth),
                        modelNo,
                        new AutomobileCatalogService.PriceCommand(
                                request.priceType(),
                                request.amount(),
                                request.sourceName(),
                                request.sourceReference(),
                                request.quotedAt()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/models/{modelNo}/publish")
    public ApiResponse<ModelDetailView> publish(
            Authentication auth,
            @PathVariable String modelNo
    ) {
        return ApiResponse.success(
                service.publishModel(userId(auth), modelNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/models/{modelNo}/off-shelf")
    public ApiResponse<ModelDetailView> offShelf(
            Authentication auth,
            @PathVariable String modelNo
    ) {
        return ApiResponse.success(
                service.offShelfModel(userId(auth), modelNo),
                RequestContext.currentRequestId()
        );
    }

    private long userId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }

    public record BrandRequest(
            @NotBlank @Size(max = 100) String brandName,
            Integer sortOrder,
            @Size(max = 24) String status
    ) {
    }

    public record ModelRequest(
            @NotNull Long brandId,
            @NotBlank @Size(max = 32) String categoryCode,
            @NotBlank @Size(max = 200) String modelName,
            @Size(max = 500) String summary,
            @Size(max = 20000) String description,
            String parametersJson,
            Integer sortOrder
    ) {
    }

    public record MediaRequest(List<String> fileNos) {
    }

    public record ColorRequest(
            @NotBlank @Size(max = 100) String colorName,
            @Size(max = 16) String colorHex,
            Integer sortOrder,
            @Size(max = 24) String status
    ) {
    }

    public record VersionRequest(
            @NotBlank @Size(max = 150) String versionName,
            Integer versionYear,
            Integer sortOrder,
            @Size(max = 24) String status
    ) {
    }

    public record PriceRequest(
            @NotBlank @Size(max = 24) String priceType,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotBlank @Size(max = 200) String sourceName,
            @Size(max = 500) String sourceReference,
            @NotNull Instant quotedAt
    ) {
    }
}
