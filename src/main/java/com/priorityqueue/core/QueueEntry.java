package com.priorityqueue.core;

import java.util.UUID;

public class QueueEntry {
    private final UUID uuid;
    private final String username;
    private final int baseWeight;
    private final long joinTimeMs;

    public QueueEntry(UUID uuid, String username, int baseWeight, long joinTimeMs) {
        this.uuid = uuid;
        this.username = username;
        this.baseWeight = baseWeight;
        this.joinTimeMs = joinTimeMs;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getUsername() {
        return username;
    }

    public int getBaseWeight() {
        return baseWeight;
    }

    public long getJoinTimeMs() {
        return joinTimeMs;
    }
}
