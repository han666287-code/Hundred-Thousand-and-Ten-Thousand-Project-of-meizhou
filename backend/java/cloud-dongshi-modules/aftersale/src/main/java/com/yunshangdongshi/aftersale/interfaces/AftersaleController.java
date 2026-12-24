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
@RequestMapping("/api/v1/aftersales")
public class AftersaleController {
    private final AftersaleService service;

    public AftersaleController(AftersaleService service) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse<AftersaleRecord> create(Authentication auth, @RequestBody CreateRequest request) {
        return ApiResponse.success(service.create(
                Long.parseLong(auth.getName()), request.orderNo(), request.orderItemId(),
                request.type(), request.reason()
        ), RequestContext.currentRequestId());
    }

    @GetMapping
    public ApiResponse<List<AftersaleRecord>> list(
            Authentication auth,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return ApiResponse.success(
                service.listForUser(Long.parseLong(auth.getName()), limit),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{no}/refund")
    public ApiResponse<Void> refund(
            Authentication auth,
            @PathVariable String no,
            @RequestHeader("Idempotency-Key") String key,
            @RequestBody RefundRequest request
    ) {
        service.processRefund(
                Long.parseLong(auth.getName()), no, request.amount(), key
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/{no}/confirm")
    public ApiResponse<Void> confirm(Authentication auth, @PathVariable String no) {
        service.confirmResult(Long.parseLong(auth.getName()), no);
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    public record CreateRequest(String orderNo, long orderItemId, String type, String reason) {}
    public record RefundRequest(BigDecimal amount) {}
}
