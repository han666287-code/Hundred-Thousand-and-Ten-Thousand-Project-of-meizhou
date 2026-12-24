package com.yunshangdongshi.payment.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.payment.application.PaymentConfigurationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/payments")
public class AdminPaymentController {
    private final PaymentConfigurationService service;

    public AdminPaymentController(PaymentConfigurationService service) {
        this.service = service;
    }

    @GetMapping("/config-status")
    public ApiResponse<PaymentConfigurationService.PaymentConfigStatus> configStatus(Authentication auth) {
        return ApiResponse.success(
                service.status(Long.parseLong(auth.getName())),
                RequestContext.currentRequestId()
        );
    }
}
