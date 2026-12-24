package com.yunshangdongshi.aftersale.interfaces;

import com.yunshangdongshi.aftersale.application.AftersaleService;
import com.yunshangdongshi.aftersale.domain.AftersaleRecord;
import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/aftersales")
public class AdminAftersaleController {
    private final AftersaleService service;

    public AdminAftersaleController(AftersaleService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<AftersaleRecord>> list(
            Authentication auth,
            @RequestParam long villageId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return ApiResponse.success(
                service.listForAdmin(Long.parseLong(auth.getName()), villageId, status, limit),
                RequestContext.currentRequestId()
        );
    }
}
