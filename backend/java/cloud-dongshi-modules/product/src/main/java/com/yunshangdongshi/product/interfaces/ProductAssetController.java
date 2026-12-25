package com.yunshangdongshi.product.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.product.application.ProductService;
import com.yunshangdongshi.product.domain.ProductMediaRecord;
import com.yunshangdongshi.product.domain.ProductQualificationRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ProductAssetController {
    private final ProductService service;

    public ProductAssetController(ProductService service) {
        this.service = service;
    }

    @PutMapping("/products/{productId}/media")
    public ApiResponse<List<ProductMediaRecord>> replaceMedia(
            Authentication auth,
            @PathVariable long productId,
            @RequestBody MediaRequest request
    ) {
        return ApiResponse.success(
                service.replaceMedia(Long.parseLong(auth.getName()), productId, request.fileNos()),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/products/{productId}/media")
    public ApiResponse<List<ProductMediaRecord>> listMedia(@PathVariable long productId) {
        return ApiResponse.success(service.listMedia(productId), RequestContext.currentRequestId());
    }

    @PostMapping("/products/{productId}/qualifications")
    public ApiResponse<ProductQualificationRecord> submitQualification(
            Authentication auth,
            @PathVariable long productId,
            @RequestBody QualificationRequest request
    ) {
        return ApiResponse.success(
                service.submitQualification(
                        Long.parseLong(auth.getName()), productId,
                        request.qualificationName(), request.fileNo()
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/products/{productId}/qualifications")
    public ApiResponse<List<ProductQualificationRecord>> approvedQualifications(@PathVariable long productId) {
        return ApiResponse.success(
                service.listApprovedQualifications(productId),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/admin/products/{productId}/qualifications")
    public ApiResponse<List<ProductQualificationRecord>> adminQualifications(
            Authentication auth,
            @PathVariable long productId
    ) {
        return ApiResponse.success(
                service.listQualificationsForAdmin(Long.parseLong(auth.getName()), productId),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/admin/products/qualifications/{qualificationId}/review")
    public ApiResponse<ProductQualificationRecord> reviewQualification(
            Authentication auth,
            @PathVariable long qualificationId,
            @RequestBody ReviewRequest request
    ) {
        return ApiResponse.success(
                service.reviewQualification(
                        Long.parseLong(auth.getName()), qualificationId,
                        request.decision(), request.rejectReason()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record MediaRequest(List<String> fileNos) {
    }

    public record QualificationRequest(String qualificationName, String fileNo) {
    }

    public record ReviewRequest(String decision, String rejectReason) {
    }
}
