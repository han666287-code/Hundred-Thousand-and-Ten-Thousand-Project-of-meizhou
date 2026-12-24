package com.yunshangdongshi.identity.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.identity.application.AdminAuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/admin")
public class AdminAuthController {
    private final AdminAuthService service;

    public AdminAuthController(AdminAuthService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public ApiResponse<AdminAuthService.AuthTokens> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(service.login(request.username(), request.password()),
                RequestContext.currentRequestId());
    }

    @PostMapping("/refresh")
    public ApiResponse<AdminAuthService.AuthTokens> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.success(service.refresh(request.refreshToken()),
                RequestContext.currentRequestId());
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(Authentication authentication) {
        if (authentication instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken jwt) {
            service.revoke(jwt.getToken().getClaimAsString("sid"));
        }
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }
}
