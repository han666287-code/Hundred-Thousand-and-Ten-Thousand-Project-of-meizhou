package com.yunshangdongshi.aftersale.interfaces;

import com.yunshangdongshi.aftersale.application.AftersaleService;
import com.yunshangdongshi.aftersale.application.AftersaleEvidenceService;
import com.yunshangdongshi.aftersale.domain.AftersaleEvidenceRecord;
import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/aftersales")
public class AdminAftersaleController {
    private final AftersaleService service;
    private final AftersaleEvidenceService evidenceService;

    public AdminAftersaleController(
            AftersaleService service,
            AftersaleEvidenceService evidenceService
    ) {
        this.service = service;
        this.evidenceService = evidenceService;
    }

    @GetMapping
    public ApiResponse<List<AftersaleRecord>> list(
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

    @PostMapping("/{no}/reissue")
    public ApiResponse<Void> reissue(
            Authentication auth,
            @PathVariable String no,
            @RequestBody OutboundRequest request
    ) {
        service.processReissue(
                Long.parseLong(auth.getName()), no, request.quantity(), request.remark()
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/{no}/exchange")
    public ApiResponse<Void> exchange(
            Authentication auth,
            @PathVariable String no,
            @RequestBody OutboundRequest request
    ) {
        service.processExchange(
                Long.parseLong(auth.getName()), no, request.quantity(), request.remark()
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/{no}/compensation")
    public ApiResponse<Void> compensation(
            Authentication auth,
            @PathVariable String no,
            @RequestHeader("Idempotency-Key") String key,
            @RequestBody CompensationRequest request
    ) {
        service.processCompensation(
                Long.parseLong(auth.getName()), no, request.amount(),
                request.problemLevel(), request.compensationBasis(),
                request.negotiatedResult(), request.remark(), key
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/{no}/request-supplement")
    public ApiResponse<Void> requestSupplement(
            Authentication auth,
            @PathVariable String no,
            @RequestBody ReasonRequest request
    ) {
        evidenceService.requestSupplement(
                Long.parseLong(auth.getName()), no, request.reason()
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/{no}/waive-evidence")
    public ApiResponse<Void> waiveEvidence(
            Authentication auth,
            @PathVariable String no,
            @RequestBody ReasonRequest request
    ) {
        evidenceService.waiveEvidence(
                Long.parseLong(auth.getName()), no, request.reason()
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/{no}/risk-review")
    public ApiResponse<Void> reviewDuplicateRisk(
            Authentication auth,
            @PathVariable String no,
            @RequestBody RiskReviewRequest request
    ) {
        evidenceService.reviewDuplicateRisk(
                Long.parseLong(auth.getName()), no, request.decision(), request.reason()
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @GetMapping("/{no}/evidence")
    public ApiResponse<List<AftersaleEvidenceRecord>> evidence(
            Authentication auth,
            @PathVariable String no
    ) {
        return ApiResponse.success(
                evidenceService.listForAdmin(Long.parseLong(auth.getName()), no),
                RequestContext.currentRequestId()
        );
    }

    public record OutboundRequest(int quantity, String remark) {}
    public record CompensationRequest(
            BigDecimal amount,
            String problemLevel,
            String compensationBasis,
            String negotiatedResult,
            String remark
    ) {}
    public record ReasonRequest(String reason) {}
    public record RiskReviewRequest(String decision, String reason) {}
}
