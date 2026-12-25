package com.yunshangdongshi.infrastructure.transaction;

import org.junit.jupiter.api.Test;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransactionRetryExecutorTest {
    @Test
    void retriesPessimisticDeadlockWithFreshTransactions() {
        CountingTransactionManager transactionManager = new CountingTransactionManager();
        TransactionRetryExecutor executor = new TransactionRetryExecutor(transactionManager, 3, 0);
        AtomicInteger calls = new AtomicInteger();

        executor.execute(() -> {
            if (calls.incrementAndGet() < 3) {
                throw new PessimisticLockingFailureException("deadlock");
            }
        });

        assertEquals(3, calls.get());
        assertEquals(3, transactionManager.begins);
        assertEquals(2, transactionManager.rollbacks);
        assertEquals(1, transactionManager.commits);
    }

    @Test
    void exhaustsRetryLimitAndDoesNotRetryNonLockFailure() {
        CountingTransactionManager transactionManager = new CountingTransactionManager();
        TransactionRetryExecutor executor = new TransactionRetryExecutor(transactionManager, 2, 0);
        AtomicInteger lockCalls = new AtomicInteger();
        assertThrows(PessimisticLockingFailureException.class, () -> executor.execute(() -> {
            lockCalls.incrementAndGet();
            throw new PessimisticLockingFailureException("still deadlocked");
        }));
        assertEquals(2, lockCalls.get());
        assertEquals(2, transactionManager.rollbacks);

        CountingTransactionManager otherManager = new CountingTransactionManager();
        TransactionRetryExecutor otherExecutor = new TransactionRetryExecutor(otherManager, 3, 0);
        AtomicInteger businessCalls = new AtomicInteger();
        assertThrows(IllegalArgumentException.class, () -> otherExecutor.execute(() -> {
            businessCalls.incrementAndGet();
            throw new IllegalArgumentException("business failure");
        }));
        assertEquals(1, businessCalls.get());
        assertEquals(1, otherManager.rollbacks);
    }

    private static class CountingTransactionManager extends AbstractPlatformTransactionManager {
        private int begins;
        private int commits;
        private int rollbacks;

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
            begins++;
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            commits++;
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            rollbacks++;
        }
    }
}
