package com.yunshangdongshi.finance.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.finance.application.CommissionAdjustmentService;
import com.yunshangdongshi.finance.domain.CommissionAccrualRecord;
import com.yunshangdongshi.finance.domain.CommissionAdjustmentRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/commission-accruals")
public class AdminCommissionAccountingController {
    private final CommissionAdjustmentService service;

    public AdminCommissionAccountingController(
            CommissionAdjustmentService service
    ) {
        this.service = service;
    }

    @GetMapping("/{orderNo}")
    public ApiResponse<CommissionAccrualRecord> accrual(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                service.accrual(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{orderNo}/adjustments")
    public ApiResponse<List<CommissionAdjustmentRecord>> adjustments(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                service.adjustments(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/adjustments/{adjustmentNo}/confirm")
    public ApiResponse<CommissionAdjustmentService.AdjustmentResult> confirm(
            Authentication auth,
            @PathVariable String adjustmentNo,
            @RequestBody CommissionAdjustmentService.ConfirmRequest request
    ) {
        return ApiResponse.success(
                service.confirm(
                        Long.parseLong(auth.getName()), adjustmentNo, request
                ),
                RequestContext.currentRequestId()
        );
    }
}
