package com.yunshangdongshi.aftersale.interfaces;

import com.yunshangdongshi.aftersale.application.AftersaleService;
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

    public AdminAftersaleController(AftersaleService service) {
        this.service = service;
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

    public record OutboundRequest(int quantity, String remark) {}
    public record CompensationRequest(
            BigDecimal amount,
            String problemLevel,
            String compensationBasis,
            String negotiatedResult,
            String remark
    ) {}
}
