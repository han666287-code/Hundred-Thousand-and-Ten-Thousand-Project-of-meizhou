package com.yunshangdongshi.payment.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.payment.application.PaymentConfigurationService;
import com.yunshangdongshi.payment.application.DailyPaymentReconciliationService;
import com.yunshangdongshi.payment.application.PaymentMerchantService;
import com.yunshangdongshi.payment.application.PaymentPlanQueryService;
import com.yunshangdongshi.payment.application.PaymentReconciliationService;
import com.yunshangdongshi.payment.application.PaymentRefundService;
import com.yunshangdongshi.payment.application.PaymentRecoveryService;
import com.yunshangdongshi.payment.application.PaymentReconciliationQueueService;
import com.yunshangdongshi.payment.domain.PaymentMerchantRecord;
import com.yunshangdongshi.payment.domain.PaymentPlanView;
import com.yunshangdongshi.payment.domain.PaymentReconciliationItemRecord;
import com.yunshangdongshi.payment.domain.RefundOrderRecord;
import com.yunshangdongshi.payment.persistence.PaymentMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/payments")
public class AdminPaymentController {
    private final PaymentConfigurationService configurationService;
    private final PaymentRecoveryService recoveryService;
    private final PaymentMerchantService merchantService;
    private final PaymentPlanQueryService planQueryService;
    private final PaymentRefundService refundService;
    private final PaymentReconciliationService reconciliationService;
    private final DailyPaymentReconciliationService dailyReconciliationService;
    private final PaymentReconciliationQueueService reconciliationQueueService;

    public AdminPaymentController(
            PaymentConfigurationService configurationService,
            PaymentRecoveryService recoveryService,
            PaymentMerchantService merchantService,
            PaymentPlanQueryService planQueryService,
            PaymentRefundService refundService,
            PaymentReconciliationService reconciliationService,
            DailyPaymentReconciliationService dailyReconciliationService,
            PaymentReconciliationQueueService reconciliationQueueService
    ) {
        this.configurationService = configurationService;
        this.recoveryService = recoveryService;
        this.merchantService = merchantService;
        this.planQueryService = planQueryService;
        this.refundService = refundService;
        this.reconciliationService = reconciliationService;
        this.dailyReconciliationService = dailyReconciliationService;
        this.reconciliationQueueService = reconciliationQueueService;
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
            @Valid @RequestBody RecoveryRequest request
    ) {
        return ApiResponse.success(
                recoveryService.verifyExpiredPayments(
                        Long.parseLong(auth.getName()),
                        request.limit() == null ? 100 : request.limit(),
                        request.reason()
                ),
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
            @Valid @RequestBody ResolveRequest request
    ) {
        recoveryService.resolveException(
                Long.parseLong(auth.getName()), exceptionNo, request.resolution()
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @GetMapping("/merchants")
    public ApiResponse<List<PaymentMerchantRecord>> merchants(
            Authentication auth,
            @RequestParam(required = false) Long villageId
    ) {
        return ApiResponse.success(
                merchantService.list(Long.parseLong(auth.getName()), villageId),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/merchants")
    public ApiResponse<PaymentMerchantRecord> registerMerchant(
            Authentication auth,
            @Valid @RequestBody MerchantRequest request
    ) {
        return ApiResponse.success(
                merchantService.registerDraft(
                        Long.parseLong(auth.getName()),
                        new PaymentMerchantService.MerchantCommand(
                                request.channel(),
                                request.providerMode(),
                                request.serviceProviderId(),
                                request.merchantId(),
                                request.subMerchantId(),
                                request.appId(),
                                request.legalEntityName(),
                                request.scopeType(),
                                request.scopeId(),
                                request.credentialRef(),
                                request.credentialVersion(),
                                request.effectiveTo(),
                                request.reason()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/plans/{paymentPlanNo}")
    public ApiResponse<PaymentPlanView> plan(
            Authentication auth,
            @PathVariable String paymentPlanNo
    ) {
        return ApiResponse.success(
                planQueryService.getForAdmin(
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
                refundService.listForAdmin(
                        Long.parseLong(auth.getName()), orderNo
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/reconciliation-overview")
    public ApiResponse<PaymentReconciliationService.ReconciliationOverview> reconciliationOverview(
            Authentication auth
    ) {
        return ApiResponse.success(
                reconciliationService.overview(Long.parseLong(auth.getName())),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/reconciliation/daily")
    public ApiResponse<PaymentReconciliationQueueService.DailyReconciliationView>
            runDailyReconciliation(
                    Authentication auth,
                    @Valid @RequestBody DailyReconciliationRequest request
            ) {
        return ApiResponse.success(
                dailyReconciliationService.run(
                        Long.parseLong(auth.getName()),
                        new DailyPaymentReconciliationService.DailyRunRequest(
                                request.businessDate(),
                                request.channel(),
                                request.merchantConfigNo()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/reconciliation/batches/{batchNo}")
    public ApiResponse<PaymentReconciliationQueueService.DailyReconciliationView>
            reconciliationBatch(
                    Authentication auth,
                    @PathVariable String batchNo
            ) {
        return ApiResponse.success(
                reconciliationQueueService.batch(
                        Long.parseLong(auth.getName()), batchNo
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/reconciliation/items")
    public ApiResponse<List<PaymentReconciliationItemRecord>>
            reconciliationQueue(
                    Authentication auth,
                    @RequestParam(required = false) String status,
                    @RequestParam(required = false) String reconciliationType,
                    @RequestParam(defaultValue = "100") int limit
            ) {
        return ApiResponse.success(
                reconciliationQueueService.queue(
                        Long.parseLong(auth.getName()),
                        status,
                        reconciliationType,
                        limit
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/reconciliation/items/{itemNo}/resolve")
    public ApiResponse<PaymentReconciliationQueueService.ResolutionResult>
            resolveReconciliationItem(
                    Authentication auth,
                    @PathVariable String itemNo,
                    @Valid @RequestBody ReconciliationResolveRequest request
            ) {
        return ApiResponse.success(
                reconciliationQueueService.resolve(
                        Long.parseLong(auth.getName()),
                        itemNo,
                        new PaymentReconciliationQueueService.ResolutionRequest(
                                request.resolution()
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    public record RecoveryRequest(
            @NotBlank @Size(max = 500) String reason,
            Integer limit
    ) {
    }

    public record ResolveRequest(
            @NotBlank @Size(max = 500) String resolution
    ) {
    }

    public record DailyReconciliationRequest(
            @NotNull LocalDate businessDate,
            @NotBlank @Size(max = 32) String channel,
            @Size(max = 64) String merchantConfigNo
    ) {
    }

    public record ReconciliationResolveRequest(
            @NotBlank @Size(max = 1000) String resolution
    ) {
    }

    public record MerchantRequest(
            @NotBlank @Size(max = 32) String channel,
            @NotBlank @Size(max = 32) String providerMode,
            @NotBlank @Size(max = 128) String serviceProviderId,
            @Size(max = 128) String merchantId,
            @NotBlank @Size(max = 128) String subMerchantId,
            @NotBlank @Size(max = 128) String appId,
            @NotBlank @Size(max = 200) String legalEntityName,
            @NotBlank @Size(max = 24) String scopeType,
            @NotNull Long scopeId,
            @NotBlank @Size(max = 255) String credentialRef,
            @Size(max = 64) String credentialVersion,
            LocalDateTime effectiveTo,
            @NotBlank @Size(max = 500) String reason
    ) {
    }
}
