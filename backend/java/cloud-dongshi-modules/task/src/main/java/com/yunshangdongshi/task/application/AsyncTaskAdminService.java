package com.yunshangdongshi.task.application;

import com.yunshangdongshi.audit.application.AuditService;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.organization.application.PermissionService;
import com.yunshangdongshi.task.domain.AsyncTaskAttemptRecord;
import com.yunshangdongshi.task.domain.AsyncTaskRecord;
import com.yunshangdongshi.task.persistence.AsyncTaskMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class AsyncTaskAdminService {
    public static final String READ_PERMISSION = "async:task:read";
    public static final String MANAGE_PERMISSION = "async:task:manage";
    private static final Set<String> STATUSES = Set.of(
            "PENDING",
            "RUNNING",
            "RETRY_WAIT",
            "SUCCEEDED",
            "FAILED",
            "CANCELLED"
    );

    private final AsyncTaskService service;
    private final AsyncTaskMapper mapper;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public AsyncTaskAdminService(
            AsyncTaskService service,
            AsyncTaskMapper mapper,
            PermissionService permissionService,
            AuditService auditService
    ) {
        this.service = service;
        this.mapper = mapper;
        this.permissionService = permissionService;
        this.auditService = auditService;
    }

    public List<TaskDetailView> list(
            long operatorUserId,
            String status,
            String taskType,
            int limit
    ) {
        permissionService.requireAccess(
                operatorUserId,
                READ_PERMISSION,
                null,
                null,
                null
        );
        String normalizedStatus = status == null || status.isBlank()
                ? null : status.trim().toUpperCase();
        if (normalizedStatus != null
                && !STATUSES.contains(normalizedStatus)) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "任务状态不合法"
            );
        }
        return service.list(normalizedStatus, taskType, limit).stream()
                .map(this::toView)
                .toList();
    }

    public TaskDetailView retry(
            long operatorUserId,
            String taskNo,
            String reason
    ) {
        permissionService.requireAccess(
                operatorUserId,
                MANAGE_PERMISSION,
                null,
                null,
                null
        );
        String normalizedReason = requiredReason(reason);
        AsyncTaskRecord task = service.retryFailed(
                taskNo,
                service.now()
        );
        auditService.record(
                operatorUserId,
                task.organizationId(),
                task.villageId(),
                "ASYNC_TASK",
                "MANUAL_RETRY",
                "ASYNC_TASK",
                task.taskNo(),
                "SUCCESS",
                normalizedReason
        );
        return toView(task);
    }

    private TaskDetailView toView(AsyncTaskRecord task) {
        return new TaskDetailView(
                task,
                mapper.selectLatestAttempt(task.id())
        );
    }

    private String requiredReason(String value) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "任务重试原因不能为空"
            );
        }
        String normalized = value.trim();
        if (normalized.length() > 500) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "任务重试原因过长"
            );
        }
        return normalized;
    }

    public record TaskDetailView(
            AsyncTaskRecord task,
            AsyncTaskAttemptRecord latestAttempt
    ) {
    }
}
