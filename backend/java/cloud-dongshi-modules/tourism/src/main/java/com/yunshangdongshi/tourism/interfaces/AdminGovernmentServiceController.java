package com.yunshangdongshi.tourism.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.tourism.application.GovernmentServiceColumnService;
import com.yunshangdongshi.tourism.application.GovernmentServiceColumnService.AdminColumnView;
import com.yunshangdongshi.tourism.application.GovernmentServiceColumnService.ColumnCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/government/columns")
public class AdminGovernmentServiceController {
    private final GovernmentServiceColumnService service;

    public AdminGovernmentServiceController(
            GovernmentServiceColumnService service
    ) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<AdminColumnView>> columns(
            Authentication authentication
    ) {
        return ApiResponse.success(
                service.listAdminColumns(userId(authentication)),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping
    public ApiResponse<AdminColumnView> create(
            Authentication authentication,
            @Valid @RequestBody ColumnRequest request
    ) {
        return ApiResponse.success(
                service.createColumn(
                        userId(authentication),
                        command(request)
                ),
                RequestContext.currentRequestId()
        );
    }

    @PutMapping("/{columnNo}")
    public ApiResponse<AdminColumnView> update(
            Authentication authentication,
            @PathVariable String columnNo,
            @Valid @RequestBody ColumnRequest request
    ) {
        return ApiResponse.success(
                service.updateColumn(
                        userId(authentication),
                        columnNo,
                        command(request)
                ),
                RequestContext.currentRequestId()
        );
    }

    private ColumnCommand command(ColumnRequest request) {
        return new ColumnCommand(
                request.title(),
                request.summary(),
                request.accessType(),
                request.information(),
                request.externalUrl(),
                request.jumpNotice(),
                request.sourceName(),
                request.responsibleSubject(),
                request.status(),
                request.sortOrder()
        );
    }

    private long userId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }

    public record ColumnRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 1000) String summary,
            @NotBlank String accessType,
            @Size(max = 100000) String information,
            @Size(max = 1000) String externalUrl,
            @Size(max = 1000) String jumpNotice,
            @NotBlank @Size(max = 200) String sourceName,
            @NotBlank @Size(max = 200) String responsibleSubject,
            String status,
            Integer sortOrder
    ) {
    }
}
