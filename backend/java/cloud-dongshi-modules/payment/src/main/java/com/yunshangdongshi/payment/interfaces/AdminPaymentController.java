package com.yunshangdongshi.payment.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.payment.application.PaymentConfigurationService;
import com.yunshangdongshi.payment.application.PaymentRecoveryService;
import com.yunshangdongshi.payment.persistence.PaymentMapper;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/payments")
public class AdminPaymentController {
    private final PaymentConfigurationService configurationService;
    private final PaymentRecoveryService recoveryService;

    public AdminPaymentController(
            PaymentConfigurationService configurationService,
            PaymentRecoveryService recoveryService
    ) {
        this.configurationService = configurationService;
        this.recoveryService = recoveryService;
    }

    @GetMapping("/config-status")
    public ApiResponse<PaymentConfigurationService.PaymentConfigStatus> configStatus(Authentication auth) {
        return ApiResponse.success(
                configurationService.status(Long.parseLong(auth.getName())),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/recovery/expired")
    public ApiResponse<PaymentRecoveryService.RecoverySummary> recoverExpired(
            Authentication auth,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ApiResponse.success(
                recoveryService.verifyExpiredPayments(Long.parseLong(auth.getName()), limit),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/exceptions")
    public ApiResponse<List<PaymentMapper.PaymentExceptionRecord>> exceptions(
            Authentication auth,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ApiResponse.success(
                recoveryService.listExceptions(Long.parseLong(auth.getName()), status, limit),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/exceptions/{exceptionNo}/resolve")
    public ApiResponse<Void> resolveException(
            Authentication auth,
            @PathVariable String exceptionNo,
            @RequestBody ResolveRequest request
    ) {
        recoveryService.resolveException(
                Long.parseLong(auth.getName()), exceptionNo, request.resolution()
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    public record ResolveRequest(String resolution) {
    }
}
