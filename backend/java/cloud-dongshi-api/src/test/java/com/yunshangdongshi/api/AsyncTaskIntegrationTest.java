package com.yunshangdongshi.api;

import com.yunshangdongshi.product.infrastructure.schedule.ProductScheduleTaskPublisher;
import com.yunshangdongshi.payment.infrastructure.task.PaymentReconciliationTaskPublisher;
import com.yunshangdongshi.task.application.AsyncTaskHandler;
import com.yunshangdongshi.task.application.AsyncTaskService;
import com.yunshangdongshi.task.application.AsyncTaskWorker;
import com.yunshangdongshi.task.application.TaskExecutionException;
import com.yunshangdongshi.task.application.TaskFailureCategory;
import com.yunshangdongshi.task.domain.AsyncTaskRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:async_task_integration;MODE=MySQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.flyway.enabled=true",
                "spring.flyway.locations=filesystem:../../../database/migrations",
                "app.worker.enabled=true",
                "app.worker.initial-delay-ms=3600000",
                "app.worker.heartbeat-interval-ms=3600000",
                "app.worker.retry-delay=PT1S",
                "app.product.schedule.enabled=false",
                "app.worker.payment-timeout.enabled=false",
                "app.worker.reconciliation.enabled=false",
                "app.payment.provider=sandbox",
                "app.security.jwt.secret=0123456789abcdef0123456789abcdef",
                "app.security.jwt.issuer=test",
                "app.security.jwt.access-token-ttl=PT15M",
                "app.security.jwt.refresh-token-ttl=P7D",
                "app.security.phone.encryption-key-base64=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
                "app.security.phone.hmac-key=0123456789abcdef0123456789abcdef"
        }
)
@Import(AsyncTaskIntegrationTest.TaskTestConfiguration.class)
class AsyncTaskIntegrationTest {
    @Autowired
    private AsyncTaskService taskService;

    @Autowired
    private AsyncTaskWorker worker;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TestTaskHandler testHandler;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM async_task_attempt");
        jdbcTemplate.update("DELETE FROM async_task");
        testHandler.reset();
    }

    @Test
    void claimRenewsLeaseAndRejectsWrongCompletionToken() {
        LocalDateTime now = taskService.now();
        AsyncTaskService.EnqueueResult enqueued = enqueueTestTask(
                "claim-one",
                2,
                now.minusSeconds(1)
        );

        AsyncTaskRecord claimed = taskService.claimNext(
                "worker-a",
                Duration.ofSeconds(30),
                now
        );
        assertNotNull(claimed);
        assertEquals(enqueued.task().taskNo(), claimed.taskNo());
        assertEquals(1, claimed.attemptCount());
        assertNull(taskService.claimNext(
                "worker-b",
                Duration.ofSeconds(30),
                now.plusSeconds(1)
        ));

        assertEquals(1, taskService.renewLeases(
                "worker-a",
                now.plusSeconds(10),
                Duration.ofMinutes(1)
        ));
        assertTrue(taskService.completeSuccess(
                claimed.taskNo(),
                claimed.leaseToken(),
                now.plusSeconds(11)
        ));
        assertFalse(taskService.completeSuccess(
                claimed.taskNo(),
                "wrong-token",
                now.plusSeconds(12)
        ));

        AsyncTaskRecord completed = taskService.list(
                "SUCCEEDED",
                TestTaskHandler.TASK_TYPE,
                10
        ).getFirst();
        assertEquals("SUCCEEDED", completed.status());
        assertNull(completed.leaseToken());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM async_task_attempt "
                        + "WHERE task_id = ? AND status = 'SUCCEEDED'",
                completed.id()
        ));
    }

    @Test
    void concurrentWorkersNeverClaimSameTask() throws Exception {
        LocalDateTime now = taskService.now();
        for (int index = 0; index < 10; index++) {
            enqueueTestTask(
                    "concurrent-" + index,
                    2,
                    now.minusSeconds(1)
            );
        }
        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<AsyncTaskRecord>> futures = new ArrayList<>();
        try {
            for (int index = 0; index < 10; index++) {
                int workerIndex = index;
                futures.add(executor.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return taskService.claimNext(
                            "contender-" + workerIndex,
                            Duration.ofSeconds(30),
                            now
                    );
                }));
            }
            start.countDown();
            Set<String> taskNos = new HashSet<>();
            for (Future<AsyncTaskRecord> future : futures) {
                AsyncTaskRecord task = future.get(10, TimeUnit.SECONDS);
                if (task != null) {
                    taskNos.add(task.taskNo());
                }
            }
            assertEquals(10, taskNos.size());
            assertEquals(10, count(
                    "SELECT COUNT(*) FROM async_task WHERE status = 'RUNNING'"
            ));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void expiredLeaseIsRecoveredWithoutCreatingSecondAttempt() {
        LocalDateTime now = taskService.now();
        AsyncTaskRecord task = enqueueTestTask(
                "lease-expired",
                2,
                now.minusSeconds(1)
        ).task();
        AsyncTaskRecord claimed = taskService.claimNext(
                "worker-expired",
                Duration.ofSeconds(5),
                now
        );
        assertNotNull(claimed);
        jdbcTemplate.update(
                "UPDATE async_task SET lease_expires_at = ? WHERE id = ?",
                now.minusSeconds(1),
                task.id()
        );

        assertEquals(1, taskService.recoverExpiredLeases(now));
        AsyncTaskRecord recovered = taskService.list(
                "RETRY_WAIT",
                TestTaskHandler.TASK_TYPE,
                10
        ).getFirst();
        assertEquals(1, recovered.attemptCount());
        assertEquals("LEASE_EXPIRED", recovered.errorType());
        assertNull(recovered.leaseToken());
        assertEquals(1, count(
                "SELECT COUNT(*) FROM async_task_attempt "
                        + "WHERE task_id = ? AND status = 'LEASE_EXPIRED'",
                task.id()
        ));
    }

    @Test
    void retryBackoffEndsInFailedAndManualRetryCanSucceed() {
        testHandler.mode.set(TestTaskHandler.Mode.RETRY);
        LocalDateTime now = taskService.now();
        AsyncTaskRecord task = enqueueTestTask(
                "retry-then-manual",
                2,
                now.minusSeconds(1)
        ).task();

        AsyncTaskWorker.PollResult first = worker.pollOnce();
        assertEquals(1, first.processed());
        AsyncTaskRecord waiting = taskService.list(
                "RETRY_WAIT",
                TestTaskHandler.TASK_TYPE,
                10
        ).getFirst();
        assertEquals(1, waiting.attemptCount());
        assertEquals("TEST_RETRYABLE", waiting.errorType());
        assertTrue(waiting.nextRunAt().isAfter(now));

        jdbcTemplate.update(
                "UPDATE async_task SET next_run_at = ? WHERE id = ?",
                now.minusSeconds(1),
                task.id()
        );
        AsyncTaskWorker.PollResult second = worker.pollOnce();
        assertEquals(1, second.processed());
        AsyncTaskRecord failed = taskService.list(
                "FAILED",
                TestTaskHandler.TASK_TYPE,
                10
        ).getFirst();
        assertEquals(2, failed.attemptCount());
        assertEquals("TEST_RETRYABLE", failed.errorType());
        assertNotNull(failed.completedAt());

        AsyncTaskRecord requeued = taskService.retryFailed(
                task.taskNo(),
                taskService.now()
        );
        assertEquals("PENDING", requeued.status());
        assertEquals(3, requeued.maxAttempts());
        testHandler.mode.set(TestTaskHandler.Mode.SUCCESS);
        AsyncTaskWorker.PollResult retried = worker.pollOnce();
        assertEquals(1, retried.processed());
        AsyncTaskRecord succeeded = taskService.list(
                "SUCCEEDED",
                TestTaskHandler.TASK_TYPE,
                10
        ).getFirst();
        assertEquals(3, succeeded.attemptCount());
    }

    @Test
    void productPublisherDeduplicatesWithinTheSameSlot() {
        ProductScheduleTaskPublisher publisher =
                new ProductScheduleTaskPublisher(60_000);
        LocalDateTime now = LocalDateTime.of(
                2026, 12, 26, 1, 10, 5
        );
        var first = publisher.publishCandidate(now).orElseThrow();
        var sameSlot = publisher.publishCandidate(
                now.plusSeconds(30)
        ).orElseThrow();
        var nextSlot = publisher.publishCandidate(
                now.plusSeconds(61)
        ).orElseThrow();

        assertTrue(taskService.enqueueRecurring(first));
        assertFalse(taskService.enqueueRecurring(sameSlot));
        assertTrue(taskService.enqueueRecurring(nextSlot));
        assertEquals(2, count(
                "SELECT COUNT(*) FROM async_task WHERE task_type = ?",
                first.taskType()
        ));
    }

    @Test
    void paymentTimeoutAndDailyReconciliationHandlersCompleteAsTasks()
            throws Exception {
        LocalDateTime now = taskService.now();
        LocalDate businessDate = LocalDate.now(ZoneOffset.UTC).minusDays(1);
        String payload = objectMapper.writeValueAsString(
                new PaymentReconciliationPayload(
                        businessDate,
                        "WECHAT_SANDBOX",
                        null
                )
        );
        taskService.enqueue(new AsyncTaskService.TaskCommand(
                "PRODUCT_SCHEDULE",
                "product-schedule-handler-test",
                null,
                null,
                null,
                50,
                2,
                now.minusSeconds(1),
                "product-schedule-handler-test-key",
                null
        ));
        taskService.enqueue(new AsyncTaskService.TaskCommand(
                "PAYMENT_TIMEOUT_VERIFY",
                "timeout-test",
                null,
                null,
                null,
                50,
                2,
                now.minusSeconds(1),
                "timeout-test-key",
                null
        ));
        taskService.enqueue(new AsyncTaskService.TaskCommand(
                "DAILY_PAYMENT_RECONCILIATION",
                "reconciliation-test-" + businessDate,
                null,
                null,
                payload,
                20,
                2,
                now.minusSeconds(1),
                "reconciliation-test-key-" + businessDate,
                null
        ));

        AsyncTaskWorker.PollResult result = worker.pollOnce();
        assertEquals(3, result.processed());
        assertEquals(3, count(
                "SELECT COUNT(*) FROM async_task "
                        + "WHERE task_type IN ("
                        + "'PRODUCT_SCHEDULE',"
                        + "'PAYMENT_TIMEOUT_VERIFY',"
                        + "'DAILY_PAYMENT_RECONCILIATION') "
                        + "AND status = 'SUCCEEDED'"
        ));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM payment_reconciliation_batch "
                        + "WHERE business_date = ? "
                        + "AND channel = 'WECHAT_SANDBOX' "
                        + "AND operator_user_id IS NULL",
                businessDate
        ));
    }

    @Test
    void reconciliationPublisherSelectsCompleteUtcBusinessDate() {
        PaymentReconciliationTaskPublisher publisher =
                new PaymentReconciliationTaskPublisher(
                        objectMapper,
                        "WECHAT_SANDBOX",
                        "02:00",
                        ""
                );
        var beforeRunAt = publisher.publishCandidate(
                LocalDateTime.of(2026, 12, 26, 1, 0)
        ).orElseThrow();
        var afterRunAt = publisher.publishCandidate(
                LocalDateTime.of(2026, 12, 26, 3, 0)
        ).orElseThrow();

        PaymentReconciliationPayload beforePayload =
                objectMapper.readValue(
                        beforeRunAt.payloadJson(),
                        PaymentReconciliationPayload.class
                );
        PaymentReconciliationPayload afterPayload =
                objectMapper.readValue(
                        afterRunAt.payloadJson(),
                        PaymentReconciliationPayload.class
                );
        assertEquals(LocalDate.of(2026, 12, 24), beforePayload.businessDate());
        assertEquals(LocalDate.of(2026, 12, 25), afterPayload.businessDate());
        assertEquals("WECHAT_SANDBOX", afterPayload.channel());
        assertNull(afterPayload.merchantConfigNo());
    }

    private AsyncTaskService.EnqueueResult enqueueTestTask(
            String businessNo,
            int maxAttempts,
            LocalDateTime nextRunAt
    ) {
        return taskService.enqueue(new AsyncTaskService.TaskCommand(
                TestTaskHandler.TASK_TYPE,
                businessNo,
                null,
                null,
                null,
                10,
                maxAttempts,
                nextRunAt,
                "idem-" + businessNo,
                null
        ));
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    record PaymentReconciliationPayload(
            LocalDate businessDate,
            String channel,
            String merchantConfigNo
    ) {
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TaskTestConfiguration {
        @Bean
        TestTaskHandler testTaskHandler() {
            return new TestTaskHandler();
        }
    }

    static class TestTaskHandler implements AsyncTaskHandler {
        static final String TASK_TYPE = "TEST_TASK";

        final AtomicReference<Mode> mode = new AtomicReference<>(Mode.SUCCESS);
        final AtomicInteger executions = new AtomicInteger();

        @Override
        public String taskType() {
            return TASK_TYPE;
        }

        @Override
        public String handle(AsyncTaskRecord task) {
            executions.incrementAndGet();
            if (mode.get() == Mode.RETRY) {
                throw new TaskExecutionException(
                        TaskFailureCategory.RETRYABLE,
                        "TEST_RETRYABLE",
                        "测试可重试错误"
                );
            }
            if (mode.get() == Mode.FAIL) {
                throw new TaskExecutionException(
                        TaskFailureCategory.NON_RETRYABLE,
                        "TEST_FAILED",
                        "测试终态错误"
                );
            }
            return "ok";
        }

        void reset() {
            mode.set(Mode.SUCCESS);
            executions.set(0);
        }

        enum Mode {
            SUCCESS,
            RETRY,
            FAIL
        }
    }
}
