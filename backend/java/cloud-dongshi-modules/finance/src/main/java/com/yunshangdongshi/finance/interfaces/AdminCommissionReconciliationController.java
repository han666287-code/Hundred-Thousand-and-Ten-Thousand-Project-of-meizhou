package com.yunshangdongshi.finance.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.finance.application.CommissionMonthlyReconciliationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/v1/admin/commission-reconciliations")
public class AdminCommissionReconciliationController {
    private final CommissionMonthlyReconciliationService service;

    public AdminCommissionReconciliationController(
            CommissionMonthlyReconciliationService service
    ) {
        this.service = service;
    }

    @GetMapping("/monthly")
    public ApiResponse<CommissionMonthlyReconciliationService.MonthlyReconciliationView>
            monthly(
                    Authentication authentication,
                    @RequestParam String month,
                    @RequestParam(required = false) Long villageId
            ) {
        return ApiResponse.success(
                service.check(
                        Long.parseLong(authentication.getName()),
                        parseMonth(month),
                        villageId
                ),
                RequestContext.currentRequestId()
        );
    }

    private YearMonth parseMonth(String value) {
        try {
            return YearMonth.parse(value);
        } catch (DateTimeParseException exception) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST, "月份格式必须为 yyyy-MM"
            );
        }
    }
}
