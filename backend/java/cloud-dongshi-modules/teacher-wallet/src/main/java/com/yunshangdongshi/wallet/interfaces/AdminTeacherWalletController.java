package com.yunshangdongshi.wallet.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.wallet.application.TeacherWalletQueryService;
import com.yunshangdongshi.wallet.domain.WalletAccountView;
import com.yunshangdongshi.wallet.domain.WalletLedgerRecord;
import com.yunshangdongshi.wallet.domain.WalletReconciliationView;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/teacher-wallets")
public class AdminTeacherWalletController {
    private final TeacherWalletQueryService queryService;

    public AdminTeacherWalletController(TeacherWalletQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/{teacherId}")
    public ApiResponse<WalletAccountView> wallet(
            Authentication auth,
            @PathVariable long teacherId
    ) {
        return ApiResponse.success(
                queryService.walletForAdmin(
                        Long.parseLong(auth.getName()), teacherId
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{teacherId}/ledger")
    public ApiResponse<List<WalletLedgerRecord>> ledger(
            Authentication auth,
            @PathVariable long teacherId,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ApiResponse.success(
                queryService.ledgerForAdmin(
                        Long.parseLong(auth.getName()), teacherId, limit
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{teacherId}/reconciliation")
    public ApiResponse<WalletReconciliationView> reconciliation(
            Authentication auth,
            @PathVariable long teacherId
    ) {
        return ApiResponse.success(
                queryService.reconcile(
                        Long.parseLong(auth.getName()), teacherId
                ),
                RequestContext.currentRequestId()
        );
    }
}
