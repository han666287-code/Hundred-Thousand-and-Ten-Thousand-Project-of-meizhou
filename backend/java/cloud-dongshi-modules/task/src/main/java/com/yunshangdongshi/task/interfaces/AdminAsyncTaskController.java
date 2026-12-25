package com.yunshangdongshi.task.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.task.application.AsyncTaskAdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/async-tasks")
public class AdminAsyncTaskController {
    private final AsyncTaskAdminService service;

    public AdminAsyncTaskController(AsyncTaskAdminService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<AsyncTaskAdminService.TaskDetailView>> list(
            Authentication authentication,
            @RequestParam(required = false) String status,
            @RequestParam(required = false)
            @Size(max = 100) String taskType,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ApiResponse.success(
                service.list(
                        Long.parseLong(authentication.getName()),
                        status,
                        taskType,
                        limit
                ),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/{taskNo}/retry")
    public ApiResponse<AsyncTaskAdminService.TaskDetailView> retry(
            Authentication authentication,
            @PathVariable String taskNo,
            @Valid @RequestBody RetryRequest request
    ) {
        return ApiResponse.success(
                service.retry(
                        Long.parseLong(authentication.getName()),
                        taskNo,
                        request.reason()
                ),
                RequestContext.currentRequestId()
        );
    }

    public record RetryRequest(
            @NotBlank @Size(max = 500) String reason
    ) {
    }
}
