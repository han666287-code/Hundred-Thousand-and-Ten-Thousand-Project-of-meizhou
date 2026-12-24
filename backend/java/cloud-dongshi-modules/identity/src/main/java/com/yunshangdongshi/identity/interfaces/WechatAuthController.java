package com.yunshangdongshi.identity.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.identity.application.AdminAuthService;
import com.yunshangdongshi.identity.application.WechatAuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/wechat")
public class WechatAuthController {
    private final WechatAuthService service;
    private final AdminAuthService authService;

    public WechatAuthController(WechatAuthService service, AdminAuthService authService) {
        this.service = service;
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<AdminAuthService.AuthTokens> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(
                service.login(request.code()),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/refresh")
    public ApiResponse<AdminAuthService.AuthTokens> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.success(
                authService.refresh(request.refreshToken()),
                RequestContext.currentRequestId()
        );
    }

    public record LoginRequest(@NotBlank String code) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }
}
