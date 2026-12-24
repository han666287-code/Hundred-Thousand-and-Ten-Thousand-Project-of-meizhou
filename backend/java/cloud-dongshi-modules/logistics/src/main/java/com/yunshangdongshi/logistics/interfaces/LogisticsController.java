package com.yunshangdongshi.logistics.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.logistics.application.LogisticsService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/packages")
public class LogisticsController {
    private final LogisticsService service;

    public LogisticsController(LogisticsService service) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse<String> create(Authentication auth, @RequestBody CreateRequest request) {
        return ApiResponse.success(
                service.createPackage(
                        Long.parseLong(auth.getName()),
                        request.orderNo(), request.carrierCode(), request.trackingNo()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record CreateRequest(String orderNo, String carrierCode, String trackingNo) {}
}
