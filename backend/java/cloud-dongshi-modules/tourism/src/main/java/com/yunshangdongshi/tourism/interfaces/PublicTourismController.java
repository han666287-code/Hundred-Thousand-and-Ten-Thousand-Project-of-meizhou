package com.yunshangdongshi.tourism.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.tourism.application.TourismContentService;
import com.yunshangdongshi.tourism.application.TourismContentService.CategoryView;
import com.yunshangdongshi.tourism.application.TourismContentService.PageResult;
import com.yunshangdongshi.tourism.application.TourismContentService.PublicContentDetailView;
import com.yunshangdongshi.tourism.application.TourismContentService.PublicContentSummaryView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tourism")
public class PublicTourismController {
    private final TourismContentService service;

    public PublicTourismController(TourismContentService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryView>> categories() {
        return ApiResponse.success(
                service.listPublicCategories(),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/contents")
    public ApiResponse<PageResult<PublicContentSummaryView>> contents(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(required = false) Long villageId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listPublicContents(
                        keyword,
                        categoryCode,
                        villageId,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/contents/{contentNo}")
    public ApiResponse<PublicContentDetailView> content(
            @PathVariable String contentNo
    ) {
        return ApiResponse.success(
                service.getPublicContent(contentNo),
                RequestContext.currentRequestId()
        );
    }
}
