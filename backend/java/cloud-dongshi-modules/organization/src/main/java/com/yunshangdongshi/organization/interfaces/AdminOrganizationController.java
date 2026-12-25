package com.yunshangdongshi.organization.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.organization.application.OrganizationDirectoryService;
import com.yunshangdongshi.organization.domain.OrganizationRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/organizations")
public class AdminOrganizationController {
    private final OrganizationDirectoryService service;

    public AdminOrganizationController(
            OrganizationDirectoryService service
    ) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<OrganizationRecord>> list(
            Authentication authentication
    ) {
        return ApiResponse.success(
                service.list(Long.parseLong(authentication.getName())),
                RequestContext.currentRequestId()
        );
    }
}
