package com.yunshangdongshi.product.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.product.application.ProductPublicationService;
import com.yunshangdongshi.product.application.ProductScheduleService;
import com.yunshangdongshi.product.domain.ProductRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/products")
public class ProductPublicationController {
    private final ProductPublicationService publicationService;
    private final ProductScheduleService scheduleService;

    public ProductPublicationController(
            ProductPublicationService publicationService,
            ProductScheduleService scheduleService
    ) {
        this.publicationService = publicationService;
        this.scheduleService = scheduleService;
    }

    @PostMapping("/{productId}/publish")
    public ApiResponse<ProductRecord> publish(Authentication authentication, @PathVariable long productId) {
        return ApiResponse.success(
                publicationService.publish(Long.parseLong(authentication.getName()), productId),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/{productId}/schedule")
    public ApiResponse<ProductRecord> schedule(
            Authentication authentication,
            @PathVariable long productId,
            @RequestBody ScheduleRequest request
    ) {
        return ApiResponse.success(
                scheduleService.configure(
                        Long.parseLong(authentication.getName()), productId,
                        request.scheduledOnAt(), request.scheduledOffAt()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record ScheduleRequest(Instant scheduledOnAt, Instant scheduledOffAt) {
    }
}
