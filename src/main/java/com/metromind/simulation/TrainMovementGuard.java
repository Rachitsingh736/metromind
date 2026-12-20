package com.metromind.simulation;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Prevents two movement transactions for the same train at once.
 */
public final class TrainMovementGuard {

    private final ConcurrentHashMap<Integer, Boolean> inFlight =
            new ConcurrentHashMap<>();

    public boolean tryAcquire(int trainId) {
        return inFlight.putIfAbsent(trainId, Boolean.TRUE) == null;
    }

    public void release(int trainId) {
        inFlight.remove(trainId);
    }

    public boolean isBusy(int trainId) {
        return inFlight.containsKey(trainId);
    }
}
