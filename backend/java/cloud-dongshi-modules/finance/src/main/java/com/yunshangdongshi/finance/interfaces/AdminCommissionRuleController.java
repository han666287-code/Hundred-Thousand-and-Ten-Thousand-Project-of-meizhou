package com.yunshangdongshi.finance.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.finance.application.CommissionRuleService;
import com.yunshangdongshi.finance.domain.CommissionRuleRecord;
import com.yunshangdongshi.finance.domain.CommissionRuleVersionRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/commission-rules")
public class AdminCommissionRuleController {
    private final CommissionRuleService service;

    public AdminCommissionRuleController(CommissionRuleService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<CommissionRuleService.RuleView>> list(
            Authentication auth
    ) {
        return ApiResponse.success(
                service.list(Long.parseLong(auth.getName())),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping
    public ApiResponse<CommissionRuleRecord> create(
            Authentication auth,
            @RequestBody CommissionRuleService.RuleCreateRequest request
    ) {
        return ApiResponse.success(
                service.createRule(Long.parseLong(auth.getName()), request),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{ruleCode}/versions")
    public ApiResponse<CommissionRuleVersionRecord> createVersion(
            Authentication auth,
            @PathVariable String ruleCode,
            @RequestBody CommissionRuleService.VersionCreateRequest request
    ) {
        return ApiResponse.success(
                service.createVersion(
                        Long.parseLong(auth.getName()), ruleCode, request
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{ruleCode}/versions/{versionNo}/activate")
    public ApiResponse<CommissionRuleVersionRecord> activate(
            Authentication auth,
            @PathVariable String ruleCode,
            @PathVariable int versionNo
    ) {
        return ApiResponse.success(
                service.activateVersion(
                        Long.parseLong(auth.getName()), ruleCode, versionNo
                ),
                RequestContext.currentRequestId()
        );
    }
}
