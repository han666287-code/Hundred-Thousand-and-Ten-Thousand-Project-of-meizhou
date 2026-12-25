package com.yunshangdongshi.finance.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.finance.application.FinanceReportExportService;
import com.yunshangdongshi.finance.application.FinanceReportQueryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/admin/finance-reports")
public class AdminFinanceReportController {
    private final FinanceReportQueryService queryService;
    private final FinanceReportExportService exportService;

    public AdminFinanceReportController(
            FinanceReportQueryService queryService,
            FinanceReportExportService exportService
    ) {
        this.queryService = queryService;
        this.exportService = exportService;
    }

    @GetMapping
    public ApiResponse<FinanceReportQueryService.FinanceReportView> report(
            Authentication authentication,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant fromInclusive,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant toExclusive,
            @RequestParam(required = false) Long villageId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int pageSize
    ) {
        return ApiResponse.success(
                queryService.report(
                        Long.parseLong(authentication.getName()),
                        query(
                                fromInclusive,
                                toExclusive,
                                villageId,
                                page,
                                pageSize
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            Authentication authentication,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant fromInclusive,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant toExclusive,
            @RequestParam(required = false) Long villageId
    ) {
        FinanceReportExportService.FinanceExportFile file =
                exportService.export(
                        Long.parseLong(authentication.getName()),
                        query(fromInclusive, toExclusive, villageId, 1, 100)
                );
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.content().length)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + file.fileName() + "\""
                )
                .header("X-Export-No", file.exportNo())
                .cacheControl(CacheControl.noStore())
                .body(file.content());
    }

    private FinanceReportQueryService.FinanceReportQuery query(
            Instant fromInclusive,
            Instant toExclusive,
            Long villageId,
            int page,
            int pageSize
    ) {
        return new FinanceReportQueryService.FinanceReportQuery(
                fromInclusive,
                toExclusive,
                villageId,
                page,
                pageSize
        );
    }
}
