package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.ShareService;
import com.yunshangdongshi.system.application.ShareService.PublicShareView;
import com.yunshangdongshi.system.application.ShareService.ShareStatusView;
import com.yunshangdongshi.system.application.ShareService.VisitResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shares")
public class ShareController {
    private final ShareService service;

    public ShareController(ShareService service) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse<PublicShareView> create(
            Authentication authentication,
            @Valid @RequestBody CreateRequest request
    ) {
        return ApiResponse.success(
                service.create(
                        Long.parseLong(authentication.getName()),
                        request.targetType(),
                        request.targetId(),
                        request.source()
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{shareCode}")
    public ApiResponse<PublicShareView> get(
            @PathVariable String shareCode
    ) {
        return ApiResponse.success(
                service.getPublic(shareCode),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{shareCode}/visits")
    public ApiResponse<VisitResult> visit(
            Authentication authentication,
            @PathVariable String shareCode
    ) {
        return ApiResponse.success(
                service.recordVisit(
                        shareCode,
                        optionalUserId(authentication)
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{shareCode}/disable")
    public ApiResponse<ShareStatusView> disable(
            Authentication authentication,
            @PathVariable String shareCode
    ) {
        return ApiResponse.success(
                service.disable(
                        Long.parseLong(authentication.getName()),
                        shareCode
                ),
                RequestContext.currentRequestId()
        );
    }

    private Long optionalUserId(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return Long.parseLong(authentication.getName());
    }

    public record CreateRequest(
            @NotBlank @Size(max = 32) String targetType,
            @NotNull @Positive Long targetId,
            @NotBlank @Size(max = 100) String source
    ) {
    }
}
