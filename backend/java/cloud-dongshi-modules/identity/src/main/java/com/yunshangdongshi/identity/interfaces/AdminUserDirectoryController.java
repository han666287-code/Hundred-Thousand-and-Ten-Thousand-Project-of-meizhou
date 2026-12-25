package com.yunshangdongshi.identity.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.identity.application.UserDirectoryService;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserDirectoryController {
    private final UserDirectoryService service;

    public AdminUserDirectoryController(UserDirectoryService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<UserDirectoryService.UserOption>> search(
            Authentication authentication,
            @RequestParam(required = false)
            @Size(max = 100) String keyword,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return ApiResponse.success(
                service.search(
                        Long.parseLong(authentication.getName()),
                        keyword,
                        limit
                ),
                RequestContext.currentRequestId()
        );
    }
}
