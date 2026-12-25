package com.yunshangdongshi.wallet.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.wallet.application.TeacherWalletQueryService;
import com.yunshangdongshi.wallet.domain.WalletAccountView;
import com.yunshangdongshi.wallet.domain.WalletLedgerRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teacher-wallet")
public class TeacherWalletController {
    private final TeacherWalletQueryService queryService;

    public TeacherWalletController(TeacherWalletQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/me")
    public ApiResponse<WalletAccountView> myWallet(Authentication auth) {
        return ApiResponse.success(
                queryService.myWallet(Long.parseLong(auth.getName())),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/me/ledger")
    public ApiResponse<List<WalletLedgerRecord>> myLedger(
            Authentication auth,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ApiResponse.success(
                queryService.myLedger(Long.parseLong(auth.getName()), limit),
                RequestContext.currentRequestId()
        );
    }
}
