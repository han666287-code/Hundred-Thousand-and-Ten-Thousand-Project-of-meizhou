package com.yunshangdongshi.logistics.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.logistics.application.LogisticsGateway;
import com.yunshangdongshi.logistics.application.LogisticsConfigurationService;
import com.yunshangdongshi.logistics.application.LogisticsService;
import com.yunshangdongshi.logistics.domain.LogisticsExceptionRecord;
import com.yunshangdongshi.logistics.domain.LogisticsUrgeRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminLogisticsController {
    private final LogisticsService service;
    private final LogisticsConfigurationService configurationService;

    public AdminLogisticsController(
            LogisticsService service,
            LogisticsConfigurationService configurationService
    ) {
        this.service = service;
        this.configurationService = configurationService;
    }

    @GetMapping("/logistics/config-status")
    public ApiResponse<LogisticsConfigurationService.LogisticsConfigStatus> configStatus(
            Authentication auth,
            @RequestParam(required = false) Long villageId
    ) {
        return ApiResponse.success(
                configurationService.status(
                        Long.parseLong(auth.getName()), villageId
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/orders/{orderNo}/packages")
    public ApiResponse<List<LogisticsService.PackageView>> packages(
            Authentication auth,
            @PathVariable String orderNo
    ) {
        return ApiResponse.success(
                service.listPackagesForAdmin(Long.parseLong(auth.getName()), orderNo),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/packages/{packageNo}/refresh")
    public ApiResponse<LogisticsGateway.TrackingResult> refresh(
            Authentication auth,
            @PathVariable String packageNo
    ) {
        return ApiResponse.success(
                service.refreshForAdmin(Long.parseLong(auth.getName()), packageNo),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/logistics/exceptions")
    public ApiResponse<List<LogisticsExceptionRecord>> exceptions(
            Authentication auth,
            @RequestParam long villageId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ApiResponse.success(
                service.listExceptions(Long.parseLong(auth.getName()), villageId, status, limit),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/logistics/exceptions")
    public ApiResponse<LogisticsExceptionRecord> reportException(
            Authentication auth,
            @RequestBody ReportExceptionRequest request
    ) {
        return ApiResponse.success(
                service.reportException(
                        Long.parseLong(auth.getName()), request.orderNo(), request.packageNo(),
                        request.exceptionType(), request.description()
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/logistics/exceptions/{exceptionNo}/resolve")
    public ApiResponse<LogisticsExceptionRecord> resolveException(
            Authentication auth,
            @PathVariable String exceptionNo,
            @RequestBody HandleRequest request
    ) {
        return ApiResponse.success(
                service.resolveException(
                        Long.parseLong(auth.getName()), exceptionNo, request.handlingNote()
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/logistics/urges")
    public ApiResponse<List<LogisticsUrgeRecord>> urges(
            Authentication auth,
            @RequestParam long villageId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ApiResponse.success(
                service.listUrges(Long.parseLong(auth.getName()), villageId, status, limit),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/logistics/urges/{urgeNo}/handle")
    public ApiResponse<LogisticsUrgeRecord> handleUrge(
            Authentication auth,
            @PathVariable String urgeNo,
            @RequestBody HandleRequest request
    ) {
        return ApiResponse.success(
                service.handleUrge(
                        Long.parseLong(auth.getName()), urgeNo, request.handlingNote()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record ReportExceptionRequest(
            String orderNo,
            String packageNo,
            String exceptionType,
            String description
    ) {
    }

    public record HandleRequest(String handlingNote) {
    }
}
