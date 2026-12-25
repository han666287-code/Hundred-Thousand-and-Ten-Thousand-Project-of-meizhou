package com.yunshangdongshi.task.application;

import com.yunshangdongshi.task.domain.AsyncTaskRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
public class AsyncTaskWorker {
    private static final Logger log = LoggerFactory.getLogger(
            AsyncTaskWorker.class
    );

    private final AsyncTaskService service;
    private final Map<String, AsyncTaskHandler> handlers;
    private final List<RecurringTaskPublisher> publishers;
    private final boolean enabled;
    private final String workerId;
    private final int batchSize;
    private final Duration leaseDuration;
    private final Duration retryDelay;

    public AsyncTaskWorker(
            AsyncTaskService service,
            List<AsyncTaskHandler> handlers,
            List<RecurringTaskPublisher> publishers,
            @Value("${app.worker.enabled:true}") boolean enabled,
            @Value("${app.worker.id:}") String configuredWorkerId,
            @Value("${app.worker.batch-size:5}") int batchSize,
            @Value("${app.worker.lease-duration:PT2M}")
            Duration leaseDuration,
            @Value("${app.worker.retry-delay:PT30S}")
            Duration retryDelay
    ) {
        this.service = service;
        this.handlers = indexHandlers(handlers);
        this.publishers = List.copyOf(publishers);
        this.enabled = enabled;
        this.workerId = configuredWorkerId == null
                || configuredWorkerId.isBlank()
                ? "worker-" + UUID.randomUUID()
                : configuredWorkerId.trim();
        this.batchSize = Math.min(Math.max(batchSize, 1), 50);
        this.leaseDuration = leaseDuration;
        this.retryDelay = retryDelay;
    }

    @Scheduled(
            fixedDelayString = "${app.worker.poll-interval-ms:5000}",
            initialDelayString = "${app.worker.initial-delay-ms:60000}"
    )
    public void scheduledPoll() {
        if (enabled) {
            PollResult result = pollOnce();
            if (result.processed() > 0 || result.recovered() > 0) {
                log.info(
                        "Worker poll completed, workerId={}, created={}, recovered={}, processed={}",
                        workerId,
                        result.created(),
                        result.recovered(),
                        result.processed()
                );
            }
        }
    }

    @Scheduled(
            fixedDelayString = "${app.worker.heartbeat-interval-ms:20000}",
            initialDelayString = "${app.worker.heartbeat-interval-ms:20000}"
    )
    public void scheduledHeartbeat() {
        if (enabled) {
            int renewed = service.renewLeases(
                    workerId,
                    service.now(),
                    leaseDuration
            );
            if (renewed > 0) {
                log.debug(
                        "Worker renewed {} task leases, workerId={}",
                        renewed,
                        workerId
                );
            }
        }
    }

    public PollResult pollOnce() {
        LocalDateTime now = service.now();
        int created = publishRecurring(now);
        int recovered = service.recoverExpiredLeases(now);
        int processed = 0;
        for (int index = 0; index < batchSize; index++) {
            AsyncTaskRecord task = service.claimNext(
                    workerId,
                    leaseDuration,
                    service.now()
            );
            if (task == null) {
                break;
            }
            execute(task);
            processed++;
        }
        return new PollResult(created, recovered, processed);
    }

    public int publishRecurring(LocalDateTime now) {
        int created = 0;
        for (RecurringTaskPublisher publisher : publishers) {
            try {
                Optional<RecurringTaskDraft> candidate =
                        publisher.publishCandidate(now);
                if (candidate.isPresent()
                        && service.enqueueRecurring(candidate.get())) {
                    created++;
                }
            } catch (RuntimeException exception) {
                log.error(
                        "Recurring task publisher failed, taskType={}",
                        publisher.taskType(),
                        exception
                );
            }
        }
        return created;
    }

    private void execute(AsyncTaskRecord task) {
        LocalDateTime now = service.now();
        AsyncTaskHandler handler = handlers.get(task.taskType());
        if (handler == null) {
            service.recordFailure(
                    task.taskNo(),
                    task.leaseToken(),
                    TaskFailureCategory.NON_RETRYABLE,
                    "HANDLER_NOT_FOUND",
                    "未注册任务处理器: " + task.taskType(),
                    now,
                    retryDelay
            );
            return;
        }
        try {
            handler.handle(task);
            if (!service.completeSuccess(
                    task.taskNo(),
                    task.leaseToken(),
                    service.now()
            )) {
                log.warn(
                        "Task completion rejected because lease changed, taskNo={}, workerId={}",
                        task.taskNo(),
                        workerId
                );
            }
        } catch (TaskExecutionException exception) {
            recordFailure(task, exception);
        } catch (RuntimeException exception) {
            recordFailure(task, new TaskExecutionException(
                    TaskFailureCategory.RETRYABLE,
                    "HANDLER_EXCEPTION",
                    exception.getMessage(),
                    exception
            ));
        }
    }

    private void recordFailure(
            AsyncTaskRecord task,
            TaskExecutionException exception
    ) {
        boolean recorded = service.recordFailure(
                task.taskNo(),
                task.leaseToken(),
                exception.category(),
                exception.errorType(),
                exception.getMessage(),
                service.now(),
                retryDelay
        );
        if (recorded) {
            log.warn(
                    "Task execution failed, taskNo={}, type={}, category={}, message={}",
                    task.taskNo(),
                    task.taskType(),
                    exception.category(),
                    exception.getMessage()
            );
        } else {
            log.warn(
                    "Task failure ignored because lease changed, taskNo={}, workerId={}",
                    task.taskNo(),
                    workerId
            );
        }
    }

    private static Map<String, AsyncTaskHandler> indexHandlers(
            List<AsyncTaskHandler> handlers
    ) {
        Map<String, AsyncTaskHandler> indexed = new LinkedHashMap<>();
        for (AsyncTaskHandler handler : handlers) {
            AsyncTaskHandler previous = indexed.putIfAbsent(
                    handler.taskType(),
                    handler
            );
            if (previous != null) {
                throw new IllegalStateException(
                        "重复任务处理器: " + handler.taskType()
                );
            }
        }
        return Map.copyOf(indexed);
    }

    public String workerId() {
        return workerId;
    }

    public record PollResult(
            int created,
            int recovered,
            int processed
    ) {
    }
}
