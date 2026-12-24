package com.yunshangdongshi.system.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.system.application.ConfigService;
import com.yunshangdongshi.system.domain.ConfigRecord;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/configs")
public class ConfigController {
    private final ConfigService service;

    public ConfigController(ConfigService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<ConfigRecord>> list(
            Authentication authentication,
            @RequestParam String scopeType,
            @RequestParam(required = false) Long scopeId
    ) {
        return ApiResponse.success(
                service.list(Long.parseLong(authentication.getName()), scopeType, scopeId),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping
    public ApiResponse<Void> upsert(
            Authentication authentication,
            @Valid @RequestBody ConfigRequest request
    ) {
        service.upsert(
                Long.parseLong(authentication.getName()),
                new ConfigRecord(
                        request.scopeType(), request.scopeId(), request.configKey(),
                        request.configType(), request.configValue(), 0
                )
        );
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    public record ConfigRequest(
            @NotBlank String scopeType,
            Long scopeId,
            @NotBlank String configKey,
            @NotBlank String configType,
            String configValue
    ) {
    }
}
