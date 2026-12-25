package com.yunshangdongshi.logistics.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.logistics.application.LogisticsService;
import com.yunshangdongshi.logistics.domain.LogisticsUrgeRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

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

    @PostMapping("/{orderNo}/urges")
    public ApiResponse<LogisticsUrgeRecord> urge(
            Authentication auth,
            @PathVariable String orderNo,
            @RequestBody UrgeRequest request
    ) {
        return ApiResponse.success(
                service.createUrge(Long.parseLong(auth.getName()), orderNo, request.packageNo()),
                RequestContext.currentRequestId()
        );
    }

    public record UrgeRequest(String packageNo) {
    }
}
