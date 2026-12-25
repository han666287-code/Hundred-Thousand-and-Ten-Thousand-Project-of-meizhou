package com.yunshangdongshi.wallet.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.wallet.application.TeacherWalletCorrectionService;
import com.yunshangdongshi.wallet.domain.WalletCorrectionRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/teacher-wallet-corrections")
public class AdminTeacherWalletCorrectionController {
    private final TeacherWalletCorrectionService service;

    public AdminTeacherWalletCorrectionController(
            TeacherWalletCorrectionService service
    ) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse<WalletCorrectionRecord> request(
            Authentication auth,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody TeacherWalletCorrectionService.CorrectionRequest request
    ) {
        return ApiResponse.success(
                service.request(
                        Long.parseLong(auth.getName()), idempotencyKey, request
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping
    public ApiResponse<List<WalletCorrectionRecord>> list(
            Authentication auth,
            @RequestParam long organizationId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ApiResponse.success(
                service.list(
                        Long.parseLong(auth.getName()),
                        organizationId,
                        teacherId,
                        status,
                        limit
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{correctionNo}/review")
    public ApiResponse<TeacherWalletCorrectionService.ReviewResult> review(
            Authentication auth,
            @PathVariable String correctionNo,
            @RequestBody TeacherWalletCorrectionService.ReviewRequest request
    ) {
        return ApiResponse.success(
                service.review(
                        Long.parseLong(auth.getName()), correctionNo, request
                ),
                RequestContext.currentRequestId()
        );
    }
}
