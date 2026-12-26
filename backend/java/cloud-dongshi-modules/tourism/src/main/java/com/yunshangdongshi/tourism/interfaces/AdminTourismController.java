package com.yunshangdongshi.tourism.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.tourism.application.TourismContentService;
import com.yunshangdongshi.tourism.application.TourismContentService.AdminContentDetailView;
import com.yunshangdongshi.tourism.application.TourismContentService.CategoryCommand;
import com.yunshangdongshi.tourism.application.TourismContentService.CategoryUpdateCommand;
import com.yunshangdongshi.tourism.application.TourismContentService.CategoryView;
import com.yunshangdongshi.tourism.application.TourismContentService.ContentCommand;
import com.yunshangdongshi.tourism.application.TourismContentService.ContentSummaryView;
import com.yunshangdongshi.tourism.application.TourismContentService.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/tourism")
public class AdminTourismController {
    private final TourismContentService service;

    public AdminTourismController(TourismContentService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryView>> categories(
            Authentication authentication
    ) {
        return ApiResponse.success(
                service.listAdminCategories(userId(authentication)),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/categories")
    public ApiResponse<CategoryView> createCategory(
            Authentication authentication,
            @Valid @RequestBody CategoryRequest request
    ) {
        return ApiResponse.success(
                service.createCategory(
                        userId(authentication),
                        new CategoryCommand(
                                request.categoryCode(),
                                request.categoryName(),
                                request.sortOrder(),
                                request.status()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/categories/{categoryCode}")
    public ApiResponse<CategoryView> updateCategory(
            Authentication authentication,
            @PathVariable String categoryCode,
            @Valid @RequestBody CategoryUpdateRequest request
    ) {
        return ApiResponse.success(
                service.updateCategory(
                        userId(authentication),
                        categoryCode,
                        new CategoryUpdateCommand(
                                request.categoryName(),
                                request.sortOrder(),
                                request.status()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/contents")
    public ApiResponse<PageResult<ContentSummaryView>> contents(
            Authentication authentication,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String scopeType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(required = false) Long villageId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listAdminContents(
                        userId(authentication),
                        keyword,
                        scopeType,
                        status,
                        categoryCode,
                        villageId,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/contents/{contentNo}")
    public ApiResponse<AdminContentDetailView> content(
            Authentication authentication,
            @PathVariable String contentNo
    ) {
        return ApiResponse.success(
                service.getAdminContent(userId(authentication), contentNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/contents")
    public ApiResponse<AdminContentDetailView> createContent(
            Authentication authentication,
            @Valid @RequestBody ContentRequest request
    ) {
        return ApiResponse.success(
                service.createContent(
                        userId(authentication),
                        command(request)
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/contents/{contentNo}")
    public ApiResponse<AdminContentDetailView> updateContent(
            Authentication authentication,
            @PathVariable String contentNo,
            @Valid @RequestBody ContentRequest request
    ) {
        return ApiResponse.success(
                service.updateContent(
                        userId(authentication),
                        contentNo,
                        command(request)
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/contents/{contentNo}/submit-review")
    public ApiResponse<AdminContentDetailView> submitReview(
            Authentication authentication,
            @PathVariable String contentNo
    ) {
        return ApiResponse.success(
                service.submitReview(userId(authentication), contentNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/contents/{contentNo}/review")
    public ApiResponse<AdminContentDetailView> review(
            Authentication authentication,
            @PathVariable String contentNo,
            @Valid @RequestBody ReviewRequest request
    ) {
        return ApiResponse.success(
                service.review(
                        userId(authentication),
                        contentNo,
                        request.approved(),
                        request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/contents/{contentNo}/publish")
    public ApiResponse<AdminContentDetailView> publish(
            Authentication authentication,
            @PathVariable String contentNo
    ) {
        return ApiResponse.success(
                service.publish(userId(authentication), contentNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/contents/{contentNo}/off-shelf")
    public ApiResponse<AdminContentDetailView> offShelf(
            Authentication authentication,
            @PathVariable String contentNo,
            @Valid @RequestBody OffShelfRequest request
    ) {
        return ApiResponse.success(
                service.offShelf(
                        userId(authentication),
                        contentNo,
                        request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    private ContentCommand command(ContentRequest request) {
        return new ContentCommand(
                request.scopeType(),
                request.villageId(),
                request.categoryId(),
                request.title(),
                request.summary(),
                request.bodyText(),
                request.coverFileNo(),
                request.sourceName(),
                request.sourceReference(),
                request.sourcePublishedAt(),
                request.validFrom(),
                request.validUntil()
        );
    }

    private long userId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }

    public record CategoryRequest(
            @NotBlank @Size(max = 32) String categoryCode,
            @NotBlank @Size(max = 100) String categoryName,
            Integer sortOrder,
            String status
    ) {
    }

    public record CategoryUpdateRequest(
            @NotBlank @Size(max = 100) String categoryName,
            Integer sortOrder,
            String status
    ) {
    }

    public record ContentRequest(
            @NotBlank String scopeType,
            @Positive Long villageId,
            @NotNull @Positive Long categoryId,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 1000) String summary,
            @NotBlank @Size(max = 100000) String bodyText,
            @Size(max = 64) String coverFileNo,
            @NotBlank @Size(max = 200) String sourceName,
            @Size(max = 500) String sourceReference,
            Instant sourcePublishedAt,
            Instant validFrom,
            Instant validUntil
    ) {
    }

    public record ReviewRequest(
            @NotNull Boolean approved,
            @Size(max = 500) String reason
    ) {
    }

    public record OffShelfRequest(
            @NotBlank @Size(max = 500) String reason
    ) {
    }
}
