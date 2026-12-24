package com.yunshangdongshi.audit.interfaces;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.audit.domain.AuditEventView;
import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.organization.application.PermissionService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audit-events")
public class AuditController {
    private final AuditService auditService;
    private final PermissionService permissionService;

    public AuditController(AuditService auditService, PermissionService permissionService) {
        this.auditService = auditService;
        this.permissionService = permissionService;
    }

    @GetMapping
    public ApiResponse<List<AuditEventView>> recent(
            Authentication authentication,
            @RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Long villageId,
            @RequestParam(defaultValue = "50") int limit
    ) {
        long userId = Long.parseLong(authentication.getName());
        permissionService.requireAccess(userId, "audit:read", organizationId, villageId, null);
        return ApiResponse.success(
                auditService.recent(organizationId, villageId, limit),
                RequestContext.currentRequestId()
        );
    }
}
