package com.yunshangdongshi.payment.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.payment.application.PaymentService;
import com.yunshangdongshi.payment.application.PaymentPlanQueryService;
import com.yunshangdongshi.payment.application.PaymentRefundService;
import com.yunshangdongshi.payment.domain.PaymentPlanView;
import com.yunshangdongshi.payment.domain.RefundOrderRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService service;
    private final PaymentPlanQueryService planQueryService;
    private final PaymentRefundService refundService;

    public PaymentController(
            PaymentService service,
            PaymentPlanQueryService planQueryService,
            PaymentRefundService refundService
    ) {
        this.service = service;
        this.planQueryService = planQueryService;
        this.refundService = refundService;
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

    @PostMapping("/refund-callback")
    public ApiResponse<Void> refundCallback(
            @RequestHeader("X-Sandbox-Signature") String signature,
            @RequestBody String payload
    ) {
        refundService.callback(payload, signature);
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

    @GetMapping("/refunds/{orderNo}")
    public ApiResponse<List<RefundOrderRecord>> refunds(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                refundService.listForUser(
                        Long.parseLong(auth.getName()), orderNo
                ),
                RequestContext.currentRequestId()
        );
    }

    public record CreateRequest(String orderNo) {}
}
