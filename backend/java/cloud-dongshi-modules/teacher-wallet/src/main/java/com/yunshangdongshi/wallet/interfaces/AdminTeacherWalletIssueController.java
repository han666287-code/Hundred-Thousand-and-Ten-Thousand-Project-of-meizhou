package com.yunshangdongshi.wallet.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.wallet.application.TeacherWalletBatchService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/teacher-wallet-issues")
public class AdminTeacherWalletIssueController {
    private final TeacherWalletBatchService service;

    public AdminTeacherWalletIssueController(TeacherWalletBatchService service) {
        this.service = service;
    }

    @PostMapping("/preview")
    public ApiResponse<TeacherWalletBatchService.BatchView> preview(
            Authentication auth,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody TeacherWalletBatchService.BatchRequest request
    ) {
        return ApiResponse.success(
                service.preview(
                        Long.parseLong(auth.getName()), idempotencyKey, request
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{batchNo}")
    public ApiResponse<TeacherWalletBatchService.BatchView> view(
            Authentication auth,
            @PathVariable String batchNo
    ) {
        return ApiResponse.success(
                service.view(Long.parseLong(auth.getName()), batchNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{batchNo}/confirm")
    public ApiResponse<TeacherWalletBatchService.BatchView> confirm(
            Authentication auth,
            @PathVariable String batchNo
    ) {
        return ApiResponse.success(
                service.confirm(Long.parseLong(auth.getName()), batchNo),
                RequestContext.currentRequestId()
        );
    }
}
