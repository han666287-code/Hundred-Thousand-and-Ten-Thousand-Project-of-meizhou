package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.SensitiveWordService;
import com.yunshangdongshi.system.domain.SensitiveWordHistoryRecord;
import com.yunshangdongshi.system.domain.SensitiveWordRuleRecord;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products/dictionaries/sensitive-words")
public class SensitiveWordController {
    private final SensitiveWordService service;

    public SensitiveWordController(SensitiveWordService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<SensitiveWordRuleRecord>> list(
            Authentication auth,
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.success(
                service.listRules(Long.parseLong(auth.getName()), status),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping
    public ApiResponse<SensitiveWordRuleRecord> create(
            Authentication auth,
            @RequestBody SensitiveWordRequest request
    ) {
        return ApiResponse.success(
                service.createRule(
                        Long.parseLong(auth.getName()), request.word(), request.severity()
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/{id}")
    public ApiResponse<SensitiveWordRuleRecord> update(
            Authentication auth,
            @PathVariable long id,
            @RequestBody SensitiveWordRequest request
    ) {
        return ApiResponse.success(
                service.updateRule(
                        Long.parseLong(auth.getName()), id,
                        request.word(), request.severity(), request.status()
                ),
                RequestContext.currentRequestId()
        );
    }

    @GetMapping("/{id}/history")
    public ApiResponse<List<SensitiveWordHistoryRecord>> history(
            Authentication auth,
            @PathVariable long id
    ) {
        return ApiResponse.success(
                service.listHistory(Long.parseLong(auth.getName()), id),
                RequestContext.currentRequestId()
        );
    }

    public record SensitiveWordRequest(String word, String severity, String status) {
    }
}
