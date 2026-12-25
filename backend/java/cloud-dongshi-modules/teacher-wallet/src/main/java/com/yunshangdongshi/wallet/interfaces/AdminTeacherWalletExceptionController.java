package com.yunshangdongshi.wallet.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.wallet.application.TeacherWalletExceptionService;
import com.yunshangdongshi.wallet.domain.WalletExceptionRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/teacher-wallet-exceptions")
public class AdminTeacherWalletExceptionController {
    private final TeacherWalletExceptionService service;

    public AdminTeacherWalletExceptionController(
            TeacherWalletExceptionService service
    ) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<WalletExceptionRecord>> list(
            Authentication auth,
            @RequestParam long organizationId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ApiResponse.success(
                service.list(
                        Long.parseLong(auth.getName()),
                        organizationId,
                        status,
                        limit
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{exceptionNo}/resolve")
    public ApiResponse<WalletExceptionRecord> resolve(
            Authentication auth,
            @PathVariable String exceptionNo,
            @RequestBody ResolveRequest request
    ) {
        return ApiResponse.success(
                service.resolve(
                        Long.parseLong(auth.getName()),
                        exceptionNo,
                        request.resolution()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record ResolveRequest(String resolution) {
    }
}
