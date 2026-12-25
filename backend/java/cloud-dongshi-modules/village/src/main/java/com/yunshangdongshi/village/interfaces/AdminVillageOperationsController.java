package com.yunshangdongshi.village.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.village.application.VillageOperationsDashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/admin/villages")
public class AdminVillageOperationsController {
    private final VillageOperationsDashboardService service;

    public AdminVillageOperationsController(
            VillageOperationsDashboardService service
    ) {
        this.service = service;
    }

    @GetMapping("/{villageId}/operations-dashboard")
    public ApiResponse<VillageOperationsDashboardService.OperationsDashboardView>
            dashboard(
                    Authentication auth,
                    @PathVariable long villageId,
                    @RequestParam
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    Instant fromInclusive,
                    @RequestParam
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    Instant toExclusive
            ) {
        return ApiResponse.success(
                service.dashboard(
                        Long.parseLong(auth.getName()),
                        villageId,
                        fromInclusive,
                        toExclusive
                ),
                RequestContext.currentRequestId()
        );
    }
}
