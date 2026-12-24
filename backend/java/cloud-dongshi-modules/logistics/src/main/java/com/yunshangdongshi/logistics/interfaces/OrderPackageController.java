package com.yunshangdongshi.logistics.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.logistics.application.LogisticsService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderPackageController {
    private final LogisticsService service;

    public OrderPackageController(LogisticsService service) {
        this.service = service;
    }

    @GetMapping("/{orderNo}/packages")
    public ApiResponse<List<LogisticsService.PackageView>> list(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                service.listPackagesForUser(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }
}
