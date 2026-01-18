package com.priorityqueue.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TransferTracker {
    private final long baseRetryMs;
    private final long maxRetryMs;
    private final Map<UUID, TransferState> stateMap = new HashMap<>();

    public TransferTracker(long baseRetryMs, long maxRetryMs) {
        this.baseRetryMs = baseRetryMs;
        this.maxRetryMs = maxRetryMs;
    }

    public boolean canAttempt(UUID uuid, long nowMs) {
        TransferState state = stateMap.get(uuid);
        return state == null || nowMs >= state.nextAttemptMs();
    }

    public void markAttempt(UUID uuid, long nowMs) {
        TransferState state = stateMap.getOrDefault(uuid, new TransferState(baseRetryMs));
        stateMap.put(uuid, state.onAttempt(nowMs, maxRetryMs));
    }

    public void markSuccess(UUID uuid) {
        stateMap.remove(uuid);
    }

    public void markFailure(UUID uuid, long nowMs) {
        TransferState state = stateMap.getOrDefault(uuid, new TransferState(baseRetryMs));
        stateMap.put(uuid, state.onFailure(nowMs, maxRetryMs));
    }

    private record TransferState(long nextAttemptMs, long backoffMs) {
        TransferState(long initialBackoffMs) {
            this(0, initialBackoffMs);
        }

        TransferState onAttempt(long nowMs, long maxRetryMs) {
            return new TransferState(nowMs + backoffMs, backoffMs);
        }

        TransferState onFailure(long nowMs, long maxRetryMs) {
            long nextBackoff = Math.min(maxRetryMs, Math.max(1, backoffMs * 2));
            return new TransferState(nowMs + nextBackoff, nextBackoff);
        }
    }
}
