package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.AnalyticsProjectionService;
import com.yunshangdongshi.system.application.AnalyticsProjectionService.MetricDefinitionView;
import com.yunshangdongshi.system.application.AnalyticsProjectionService.ProjectionRowPageView;
import com.yunshangdongshi.system.application.AnalyticsProjectionService.ProjectionSummaryPageView;
import com.yunshangdongshi.system.application.AnalyticsProjectionService.RebuildResultView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/analytics")
public class AdminAnalyticsController {
    private final AnalyticsProjectionService service;

    public AdminAnalyticsController(AnalyticsProjectionService service) {
        this.service = service;
    }

    @GetMapping("/definitions")
    public ApiResponse<List<MetricDefinitionView>> definitions(
            Authentication authentication,
            @RequestParam(required = false) String domain
    ) {
        return ApiResponse.success(
                service.definitions(
                        Long.parseLong(authentication.getName()),
                        domain
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/projection-rows")
    public ApiResponse<ProjectionRowPageView> projectionRows(
            Authentication authentication,
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDateExclusive,
            @RequestParam(required = false) String domain,
            @RequestParam(required = false) String metricCode,
            @RequestParam(required = false) Long villageId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize
    ) {
        return ApiResponse.success(
                service.rows(
                        Long.parseLong(authentication.getName()),
                        fromDate,
                        toDateExclusive,
                        domain,
                        metricCode,
                        villageId,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/projection-summary")
    public ApiResponse<ProjectionSummaryPageView> projectionSummary(
            Authentication authentication,
            @RequestParam LocalDate fromDate,
            @RequestParam LocalDate toDateExclusive,
            @RequestParam(required = false) String domain,
            @RequestParam(required = false) String metricCode,
            @RequestParam(required = false) Long villageId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize
    ) {
        return ApiResponse.success(
                service.summary(
                        Long.parseLong(authentication.getName()),
                        fromDate,
                        toDateExclusive,
                        domain,
                        metricCode,
                        villageId,
                        page,
                        pageSize
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/rebuild")
    public ApiResponse<RebuildResultView> rebuild(
            Authentication authentication,
            @Valid @RequestBody RebuildRequest request
    ) {
        return ApiResponse.success(
                service.rebuild(
                        Long.parseLong(authentication.getName()),
                        request.fromDate(),
                        request.toDateExclusive()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record RebuildRequest(
            @NotNull LocalDate fromDate,
            @NotNull LocalDate toDateExclusive
    ) {
    }
}
