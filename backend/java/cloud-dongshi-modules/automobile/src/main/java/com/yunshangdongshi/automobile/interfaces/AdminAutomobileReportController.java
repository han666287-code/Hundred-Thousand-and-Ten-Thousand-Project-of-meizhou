package com.yunshangdongshi.automobile.interfaces;

import com.yunshangdongshi.automobile.application.AutomobileReportExportService;
import com.yunshangdongshi.automobile.application.AutomobileReportExportService.ExportCommand;
import com.yunshangdongshi.automobile.application.AutomobileReportExportService.ExportFile;
import com.yunshangdongshi.automobile.application.AutomobileReportService;
import com.yunshangdongshi.automobile.application.AutomobileReportService.ConversionReportView;
import com.yunshangdongshi.automobile.application.AutomobileReportService.ReportQuery;
import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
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
@RequestMapping("/api/v1/admin/automobile/reports")
public class AdminAutomobileReportController {
    private final AutomobileReportService reportService;
    private final AutomobileReportExportService exportService;

    public AdminAutomobileReportController(
            AutomobileReportService reportService,
            AutomobileReportExportService exportService
    ) {
        this.reportService = reportService;
        this.exportService = exportService;
    }

    @GetMapping("/conversion")
    public ApiResponse<ConversionReportView> conversion(
            Authentication authentication,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant fromInclusive,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant toExclusive,
            @RequestParam(required = false) Long modelId
    ) {
        return ApiResponse.success(
                reportService.conversionReport(
                        userId(authentication),
                        new ReportQuery(
                                fromInclusive,
                                toExclusive,
                                modelId
                        )
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            Authentication authentication,
            @RequestParam String reportType,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant fromInclusive,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant toExclusive,
            @RequestParam(required = false) Long modelId
    ) {
        ExportFile file = exportService.export(
                userId(authentication),
                new ExportCommand(
                        reportType,
                        fromInclusive,
                        toExclusive,
                        modelId
                )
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

    private long userId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }
}
