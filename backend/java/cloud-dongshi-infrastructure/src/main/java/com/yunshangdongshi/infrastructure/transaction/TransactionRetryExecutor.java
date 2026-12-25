package com.yunshangdongshi.infrastructure.transaction;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

@Component
public class TransactionRetryExecutor {
    private final TransactionTemplate transactionTemplate;
    private final int maxAttempts;
    private final long retryDelayMillis;

    public TransactionRetryExecutor(
            PlatformTransactionManager transactionManager,
            @Value("${app.transaction.retry.max-attempts:3}") int maxAttempts,
            @Value("${app.transaction.retry.delay-ms:25}") long retryDelayMillis
    ) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.maxAttempts = Math.max(maxAttempts, 1);
        this.retryDelayMillis = Math.max(retryDelayMillis, 0);
    }

    public <T> T execute(Supplier<T> action) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            return action.get();
        }
        PessimisticLockingFailureException lastFailure = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return transactionTemplate.execute(status -> action.get());
            } catch (PessimisticLockingFailureException exception) {
                lastFailure = exception;
                if (attempt < maxAttempts) {
                    sleepBeforeRetry(attempt);
                }
            }
        }
        throw lastFailure;
    }

    public void execute(Runnable action) {
        execute(() -> {
            action.run();
            return null;
        });
    }

    private void sleepBeforeRetry(int attempt) {
        if (retryDelayMillis == 0) {
            return;
        }
        try {
            Thread.sleep(retryDelayMillis * attempt);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Transaction retry interrupted", exception);
        }
    }
}
