package com.yunshangdongshi.review.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.review.application.ReviewService;
import com.yunshangdongshi.review.domain.ProductReviewRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/reviews")
public class AdminReviewController {
    private final ReviewService service;

    public AdminReviewController(ReviewService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<ProductReviewRecord>> list(
            Authentication auth,
            @RequestParam long villageId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return ApiResponse.success(
                service.listForAdmin(Long.parseLong(auth.getName()), villageId, status, limit),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{reviewId}/moderate")
    public ApiResponse<ProductReviewRecord> moderate(
            Authentication auth,
            @PathVariable long reviewId,
            @RequestBody ModerateRequest request
    ) {
        return ApiResponse.success(
                service.moderate(
                        Long.parseLong(auth.getName()), reviewId, request.decision(), request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record ModerateRequest(String decision, String reason) {
    }
}
