package com.yunshangdongshi.payment.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.payment.application.PaymentService;
import com.yunshangdongshi.payment.application.PaymentPlanQueryService;
import com.yunshangdongshi.payment.domain.PaymentPlanView;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService service;
    private final PaymentPlanQueryService planQueryService;

    public PaymentController(
            PaymentService service,
            PaymentPlanQueryService planQueryService
    ) {
        this.service = service;
        this.planQueryService = planQueryService;
    }

    @PostMapping("/create")
    public ApiResponse<Map<String, String>> create(
            Authentication auth,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody CreateRequest request
    ) {
        return ApiResponse.success(
                service.createPayment(Long.parseLong(auth.getName()), request.orderNo(), idempotencyKey),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/callback")
    public ApiResponse<Void> callback(
            @RequestHeader("X-Sandbox-Signature") String signature,
            @RequestBody String payload
    ) {
        service.callback(payload, signature);
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @GetMapping("/plans/{paymentPlanNo}")
    public ApiResponse<PaymentPlanView> plan(
            Authentication auth,
            @PathVariable String paymentPlanNo
    ) {
        return ApiResponse.success(
                planQueryService.getForUser(
                        Long.parseLong(auth.getName()), paymentPlanNo
                ),
                RequestContext.currentRequestId()
        );
    }

    public record CreateRequest(String orderNo) {}
}
