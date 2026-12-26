package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.ConfigBoundaryService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/config-boundaries")
public class AdminConfigBoundaryController {
    private final ConfigBoundaryService service;

    public AdminConfigBoundaryController(ConfigBoundaryService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<ConfigBoundaryService.BoundaryView> view(
            Authentication authentication
    ) {
        return ApiResponse.success(
                service.view(Long.parseLong(authentication.getName())),
                RequestContext.currentRequestId()
        );
    }
}
