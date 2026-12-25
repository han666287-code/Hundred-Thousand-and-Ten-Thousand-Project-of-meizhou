package com.yunshangdongshi.wallet.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.wallet.application.TeacherWalletMigrationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/teacher-wallet-migrations")
public class AdminTeacherWalletMigrationController {
    private final TeacherWalletMigrationService service;

    public AdminTeacherWalletMigrationController(
            TeacherWalletMigrationService service
    ) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse<TeacherWalletMigrationService.MigrationResult> migrate(
            Authentication auth,
            @RequestBody TeacherWalletMigrationService.MigrationRequest request
    ) {
        return ApiResponse.success(
                service.migrate(Long.parseLong(auth.getName()), request),
                RequestContext.currentRequestId()
        );
    }
}
