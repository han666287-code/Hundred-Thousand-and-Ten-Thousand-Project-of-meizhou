package com.yunshangdongshi.identity.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.identity.application.AccountRelationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/account-relations")
public class AccountRelationController {
    private final AccountRelationService service;

    public AccountRelationController(AccountRelationService service) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse<String> relate(
            Authentication authentication,
            @Valid @RequestBody RelationRequest request
    ) {
        return ApiResponse.success(
                service.relate(
                        Long.parseLong(authentication.getName()),
                        request.sourceUserId(), request.targetUserId(),
                        request.relationType(), request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record RelationRequest(
            @NotNull Long sourceUserId,
            @NotNull Long targetUserId,
            @NotBlank String relationType,
            @NotBlank String reason
    ) {
    }
}
