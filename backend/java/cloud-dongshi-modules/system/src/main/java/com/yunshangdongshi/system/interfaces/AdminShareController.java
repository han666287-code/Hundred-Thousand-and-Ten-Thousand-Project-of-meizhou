package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.ShareService;
import com.yunshangdongshi.system.application.ShareService.AdminShareDetailView;
import com.yunshangdongshi.system.application.ShareService.AdminShareView;
import com.yunshangdongshi.system.application.ShareService.PageResult;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/shares")
public class AdminShareController {
    private final ShareService service;

    public AdminShareController(ShareService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResult<AdminShareView>> list(
            Authentication authentication,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) Long targetId,
            @RequestParam(required = false) Long villageId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.listAdmin(
                        Long.parseLong(authentication.getName()),
                        targetType,
                        targetId,
                        villageId,
                        status,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{shareCode}")
    public ApiResponse<AdminShareDetailView> detail(
            Authentication authentication,
            @PathVariable String shareCode
    ) {
        return ApiResponse.success(
                service.getAdmin(
                        Long.parseLong(authentication.getName()),
                        shareCode
                ),
                RequestContext.currentRequestId()
        );
    }
}
