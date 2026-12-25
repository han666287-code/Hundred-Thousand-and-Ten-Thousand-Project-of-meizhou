package com.yunshangdongshi.wallet.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.wallet.application.TeacherWalletReportService;
import com.yunshangdongshi.wallet.domain.WalletLedgerRecord;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/teacher-wallet-reports")
public class AdminTeacherWalletReportController {
    private final TeacherWalletReportService service;

    public AdminTeacherWalletReportController(TeacherWalletReportService service) {
        this.service = service;
    }

    @GetMapping("/ledger")
    public ApiResponse<List<WalletLedgerRecord>> ledger(
            Authentication auth,
            @RequestParam long organizationId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) String businessType,
            @RequestParam(required = false) String entryType,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fromTime,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime toTime,
            @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.success(
                service.ledger(
                        Long.parseLong(auth.getName()),
                        new TeacherWalletReportService.ReportQuery(
                                organizationId,
                                teacherId,
                                businessType,
                                entryType,
                                fromTime,
                                toTime,
                                limit
                        )
                ),
                RequestContext.currentRequestId()
        );
    }
}
