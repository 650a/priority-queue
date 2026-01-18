package com.priorityqueue.core;

import java.util.ArrayDeque;
import java.util.Deque;

public class TransferHistory {
    private final int sampleSize;
    private final Deque<Long> completions = new ArrayDeque<>();

    public TransferHistory(int sampleSize) {
        this.sampleSize = Math.max(1, sampleSize);
    }

    public synchronized void recordTransfer(long nowMs) {
        completions.addLast(nowMs);
        while (completions.size() > sampleSize) {
            completions.removeFirst();
        }
    }

    public synchronized double estimatePerMinute(long nowMs) {
        if (completions.size() < 2) {
            return 0.0;
        }
        long first = completions.getFirst();
        long last = completions.getLast();
        long durationMs = Math.max(1, last - first);
        return (completions.size() - 1) * 60000.0 / durationMs;
    }

    public synchronized long estimateEtaMs(int position, long nowMs) {
        double perMinute = estimatePerMinute(nowMs);
        if (perMinute <= 0) {
            return -1;
        }
        double perMs = perMinute / 60000.0;
        return (long) Math.ceil(position / perMs);
    }
}
