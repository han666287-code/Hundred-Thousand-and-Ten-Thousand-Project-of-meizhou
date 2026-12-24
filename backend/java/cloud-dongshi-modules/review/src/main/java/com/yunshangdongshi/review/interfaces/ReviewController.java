package com.yunshangdongshi.review.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.review.application.ReviewService;
import com.yunshangdongshi.review.domain.ProductReviewRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ReviewController {
    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @PostMapping("/orders/{orderNo}/items/{itemId}/review")
    public ApiResponse<ProductReviewRecord> create(
            Authentication auth,
            @PathVariable String orderNo,
            @PathVariable long itemId,
            @RequestBody ReviewRequest request
    ) {
        return ApiResponse.success(service.create(
                Long.parseLong(auth.getName()), orderNo, itemId,
                request.rating(), request.content(), request.imageFileNos()
        ), RequestContext.currentRequestId());
    }

    @PutMapping("/reviews/{reviewId}")
    public ApiResponse<ProductReviewRecord> modify(
            Authentication auth,
            @PathVariable long reviewId,
            @RequestBody ReviewRequest request
    ) {
        return ApiResponse.success(service.modify(
                Long.parseLong(auth.getName()), reviewId,
                request.rating(), request.content(), request.imageFileNos()
        ), RequestContext.currentRequestId());
    }

    @DeleteMapping("/reviews/{reviewId}")
    public ApiResponse<Void> delete(Authentication auth, @PathVariable long reviewId) {
        service.delete(Long.parseLong(auth.getName()), reviewId);
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @GetMapping("/reviews/mine")
    public ApiResponse<List<ProductReviewRecord>> mine(
            Authentication auth,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return ApiResponse.success(
                service.listMine(Long.parseLong(auth.getName()), limit),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/products/{productId}/reviews")
    public ApiResponse<List<ProductReviewRecord>> productReviews(
            @PathVariable long productId,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return ApiResponse.success(
                service.listPublishedByProduct(productId, limit),
                RequestContext.currentRequestId()
        );
    }

    public record ReviewRequest(int rating, String content, List<String> imageFileNos) {
    }
}
