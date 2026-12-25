package com.yunshangdongshi.task.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.task.domain.AsyncTaskRecord;
import com.yunshangdongshi.task.persistence.AsyncTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class AsyncTaskService {
    private final AsyncTaskMapper mapper;
    private final Clock clock;

    public AsyncTaskService(
            AsyncTaskMapper mapper,
            Clock clock
    ) {
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public EnqueueResult enqueue(TaskCommand command) {
        TaskCommand normalized = normalize(command);
        LocalDateTime now = now();
        AsyncTaskRecord task = new AsyncTaskRecord(
                null,
                "TSK-" + UUID.randomUUID(),
                normalized.taskType(),
                normalized.businessNo(),
                normalized.organizationId(),
                normalized.villageId(),
                normalized.payloadJson(),
                normalized.priority(),
                "PENDING",
                normalized.maxAttempts(),
                0,
                normalized.nextRunAt() == null ? now : normalized.nextRunAt(),
                null,
                null,
                null,
                null,
                null,
                normalized.idempotencyKey(),
                normalized.createdBy(),
                now,
                now,
                null,
                null
        );
        if (mapper.insert(task) == 1) {
            return new EnqueueResult(
                    mapper.selectByBusiness(
                            normalized.taskType(),
                            normalized.businessNo()
                    ),
                    true
            );
        }
        AsyncTaskRecord existing = mapper.selectByBusiness(
                normalized.taskType(),
                normalized.businessNo()
        );
        if (existing != null) {
            if (!existing.idempotencyKey().equals(normalized.idempotencyKey())) {
                throw new BusinessException(
                        ErrorCode.CONFLICT,
                        "相同任务类型和业务编号的幂等键不一致"
                );
            }
            return new EnqueueResult(existing, false);
        }
        AsyncTaskRecord idempotencyConflict = mapper.selectByIdempotency(
                normalized.taskType(),
                normalized.idempotencyKey()
        );
        if (idempotencyConflict != null) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "相同任务幂等键对应不同业务编号"
            );
        }
        throw new BusinessException(
                ErrorCode.CONFLICT,
                "任务创建唯一约束冲突"
        );
    }

    @Transactional
    public boolean enqueueRecurring(RecurringTaskDraft draft) {
        return enqueue(new TaskCommand(
                draft.taskType(),
                draft.businessNo(),
                draft.organizationId(),
                draft.villageId(),
                draft.payloadJson(),
                draft.priority(),
                draft.maxAttempts(),
                draft.nextRunAt(),
                draft.idempotencyKey(),
                null
        )).created();
    }

    @Transactional
    public AsyncTaskRecord claimNext(
            String workerId,
            Duration leaseDuration,
            LocalDateTime now
    ) {
        requiredText(workerId, "Worker 编号", 100);
        ensurePositive(leaseDuration, "任务租约时长");
        List<Long> candidates = mapper.selectClaimableIds(now, 20);
        for (Long candidateId : candidates) {
            String leaseToken = UUID.randomUUID().toString();
            if (mapper.claim(
                    candidateId,
                    workerId,
                    leaseToken,
                    now.plus(leaseDuration),
                    now
            ) != 1) {
                continue;
            }
            AsyncTaskRecord task = mapper.selectById(candidateId);
            if (task == null) {
                throw new BusinessException(
                        ErrorCode.INTERNAL_ERROR,
                        "已领取任务不存在"
                );
            }
            mapper.insertAttempt(
                    task.id(),
                    task.attemptCount(),
                    workerId,
                    leaseToken,
                    now
            );
            return task;
        }
        return null;
    }

    @Transactional
    public boolean completeSuccess(
            String taskNo,
            String leaseToken,
            LocalDateTime now
    ) {
        AsyncTaskRecord task = mapper.selectByNo(taskNo);
        if (task == null || !matchesLease(task, leaseToken)) {
            return false;
        }
        if (mapper.completeSuccess(taskNo, leaseToken, now) != 1) {
            return false;
        }
        mapper.completeAttemptSuccess(
                task.id(),
                task.attemptCount(),
                now
        );
        return true;
    }

    @Transactional
    public boolean recordFailure(
            String taskNo,
            String leaseToken,
            TaskFailureCategory category,
            String errorType,
            String errorMessage,
            LocalDateTime now,
            Duration retryDelay
    ) {
        AsyncTaskRecord task = mapper.selectByNo(taskNo);
        if (task == null || !matchesLease(task, leaseToken)) {
            return false;
        }
        boolean retryable = category != TaskFailureCategory.NON_RETRYABLE
                && task.attemptCount() < task.maxAttempts();
        LocalDateTime nextRunAt = retryable
                ? now.plus(safeDelay(retryDelay).multipliedBy(
                        Math.max(task.attemptCount(), 1)
                ))
                : now;
        String status = retryable ? "RETRY_WAIT" : "FAILED";
        String normalizedErrorType = limited(
                errorType == null || errorType.isBlank()
                        ? (retryable ? "RETRYABLE" : "NON_RETRYABLE")
                        : errorType.trim().toUpperCase(),
                64
        );
        String normalizedMessage = limited(
                errorMessage == null || errorMessage.isBlank()
                        ? "任务执行失败"
                        : errorMessage.trim(),
                1000
        );
        LocalDateTime completedAt = retryable ? null : now;
        if (mapper.recordFailure(
                taskNo,
                leaseToken,
                status,
                nextRunAt,
                normalizedErrorType,
                normalizedMessage,
                completedAt,
                now
        ) != 1) {
            return false;
        }
        mapper.completeAttemptFailure(
                task.id(),
                task.attemptCount(),
                normalizedErrorType,
                normalizedMessage,
                now
        );
        return true;
    }

    @Transactional
    public int renewLeases(
            String workerId,
            LocalDateTime now,
            Duration leaseDuration
    ) {
        ensurePositive(leaseDuration, "任务租约时长");
        int renewed = 0;
        for (AsyncTaskRecord task : mapper.selectOwnedRunning(
                workerId,
                now
        )) {
            renewed += mapper.renewLease(
                    task.taskNo(),
                    task.leaseToken(),
                    now.plus(leaseDuration),
                    now
            );
        }
        return renewed;
    }

    @Transactional
    public int recoverExpiredLeases(LocalDateTime now) {
        int recovered = 0;
        for (AsyncTaskRecord task : mapper.selectExpiredRunning(now)) {
            if (mapper.recoverExpired(task.id(), now) != 1) {
                continue;
            }
            mapper.markAttemptLeaseExpired(
                    task.id(),
                    task.attemptCount(),
                    now
            );
            recovered++;
        }
        return recovered;
    }

    public List<AsyncTaskRecord> list(
            String status,
            String taskType,
            int limit
    ) {
        String normalizedStatus = status == null || status.isBlank()
                ? null
                : status.trim().toUpperCase();
        String normalizedType = taskType == null || taskType.isBlank()
                ? null
                : taskType.trim().toUpperCase();
        return mapper.list(
                normalizedStatus,
                normalizedType,
                Math.min(Math.max(limit, 1), 200)
        );
    }

    @Transactional
    public AsyncTaskRecord retryFailed(String taskNo, LocalDateTime now) {
        String normalizedTaskNo = requiredText(taskNo, "任务编号", 64);
        AsyncTaskRecord existing = mapper.selectByNo(normalizedTaskNo);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (!"FAILED".equals(existing.status())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "只有失败任务可以人工重试"
            );
        }
        if (mapper.requeueFailed(normalizedTaskNo, now) != 1) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "任务状态已变化"
            );
        }
        return mapper.selectByNo(normalizedTaskNo);
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock.withZone(ZoneOffset.UTC))
                .truncatedTo(ChronoUnit.MILLIS);
    }

    private TaskCommand normalize(TaskCommand command) {
        if (command == null) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "任务参数不能为空"
            );
        }
        int priority = command.priority() == null
                ? 100 : command.priority();
        int maxAttempts = command.maxAttempts() == null
                ? 3 : command.maxAttempts();
        if (priority < 1 || priority > 10000) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "任务优先级不合法"
            );
        }
        if (maxAttempts < 1 || maxAttempts > 20) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "任务最大重试次数不合法"
            );
        }
        LocalDateTime nextRunAt = command.nextRunAt() == null
                ? now()
                : command.nextRunAt().truncatedTo(ChronoUnit.MILLIS);
        return new TaskCommand(
                requiredText(command.taskType(), "任务类型", 100)
                        .toUpperCase(),
                requiredText(command.businessNo(), "业务编号", 128),
                command.organizationId(),
                command.villageId(),
                command.payloadJson(),
                priority,
                maxAttempts,
                nextRunAt,
                requiredText(command.idempotencyKey(), "任务幂等键", 128),
                command.createdBy()
        );
    }

    private boolean matchesLease(AsyncTaskRecord task, String leaseToken) {
        return "RUNNING".equals(task.status())
                && leaseToken != null
                && leaseToken.equals(task.leaseToken());
    }

    private Duration safeDelay(Duration delay) {
        if (delay == null || delay.isZero() || delay.isNegative()) {
            return Duration.ofSeconds(30);
        }
        return delay;
    }

    private void ensurePositive(Duration value, String name) {
        if (value == null || value.isZero() || value.isNegative()) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    name + "必须大于零"
            );
        }
    }

    private String requiredText(String value, String name, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    name + "不能为空"
            );
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    name + "过长"
            );
        }
        return normalized;
    }

    private String limited(String value, int maxLength) {
        return value.substring(0, Math.min(value.length(), maxLength));
    }

    public record TaskCommand(
            String taskType,
            String businessNo,
            Long organizationId,
            Long villageId,
            String payloadJson,
            Integer priority,
            Integer maxAttempts,
            LocalDateTime nextRunAt,
            String idempotencyKey,
            Long createdBy
    ) {
    }

    public record EnqueueResult(
            AsyncTaskRecord task,
            boolean created
    ) {
    }
}
