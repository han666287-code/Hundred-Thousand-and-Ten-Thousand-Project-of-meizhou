package com.yunshangdongshi.organization.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users/me")
public class PermissionController {
    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping("/permissions")
    public ApiResponse<List<String>> currentPermissions(Authentication authentication) {
        long userId = Long.parseLong(authentication.getName());
        return ApiResponse.success(
                permissionService.permissionCodes(userId),
                RequestContext.currentRequestId()
        );
    }
}
