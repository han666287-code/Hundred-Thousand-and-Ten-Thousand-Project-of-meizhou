package com.yunshangdongshi.product.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.product.application.ProductAdministrationService;
import com.yunshangdongshi.product.application.ProductPublicationService;
import com.yunshangdongshi.product.domain.ProductRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/products")
public class ProductModerationController {
    private final ProductAdministrationService administrationService;
    private final ProductPublicationService publicationService;

    public ProductModerationController(
            ProductAdministrationService administrationService,
            ProductPublicationService publicationService
    ) {
        this.administrationService = administrationService;
        this.publicationService = publicationService;
    }

    @GetMapping
    public ApiResponse<List<ProductRecord>> list(
            Authentication authentication,
            @RequestParam(required = false) Long villageId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.success(
                administrationService.listForAdmin(
                        Long.parseLong(authentication.getName()), villageId, status, limit
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{productId}/moderation")
    public ApiResponse<ProductRecord> moderate(
            Authentication authentication,
            @PathVariable long productId,
            @RequestBody ModerationRequest request
    ) {
        return ApiResponse.success(
                publicationService.moderate(
                        Long.parseLong(authentication.getName()), productId,
                        request.decision(), request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record ModerationRequest(String decision, String reason) {
    }
}
