package com.metromind.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class TrainMovementGuardTest {

    @Test
    void secondCallerDoesNotAcquireTheSameTrain() throws Exception {
        TrainMovementGuard guard = new TrainMovementGuard();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger acquired = new AtomicInteger();

        Runnable attempt = () -> {
            ready.countDown();
            try {
                go.await();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            if (guard.tryAcquire(7)) {
                acquired.incrementAndGet();
            }
        };

        Thread first = new Thread(attempt);
        Thread second = new Thread(attempt);
        first.start();
        second.start();
        ready.await();
        go.countDown();
        first.join();
        second.join();

        assertEquals(1, acquired.get());
        assertTrue(guard.isBusy(7));
        guard.release(7);
        assertFalse(guard.isBusy(7));
        assertTrue(guard.tryAcquire(7));
        guard.release(7);
    }
}
