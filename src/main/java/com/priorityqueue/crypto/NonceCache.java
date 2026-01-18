package com.priorityqueue.crypto;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class NonceCache {
    private final long ttlMs;
    private final int maxEntries;
    private final Map<String, Long> entries;

    public NonceCache(long ttlMs, int maxEntries) {
        this.ttlMs = ttlMs;
        this.maxEntries = maxEntries;
        this.entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Long> eldest) {
                return size() > NonceCache.this.maxEntries;
            }
        };
    }

    public synchronized boolean register(String nonce, long nowMs) {
        Objects.requireNonNull(nonce, "nonce");
        cleanup(nowMs);
        if (entries.containsKey(nonce)) {
            return false;
        }
        entries.put(nonce, nowMs + ttlMs);
        return true;
    }

    public synchronized void cleanup(long nowMs) {
        entries.entrySet().removeIf(entry -> entry.getValue() <= nowMs);
    }

    public synchronized int size() {
        return entries.size();
    }
}
