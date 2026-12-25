package com.yunshangdongshi.payment.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.payment.application.PaymentService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService service;
    public PaymentController(PaymentService service) { this.service = service; }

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

    public record CreateRequest(String orderNo) {}
}
