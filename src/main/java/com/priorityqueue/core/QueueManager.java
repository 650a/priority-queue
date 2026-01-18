package com.priorityqueue.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class QueueManager {
    private final Map<UUID, QueueEntry> entries = new ConcurrentHashMap<>();
    private final long agingIntervalMs;
    private final int agingStep;
    private final int agingMaxBonus;

    public QueueManager(long agingIntervalSeconds, int agingStep, int agingMaxBonus) {
        this.agingIntervalMs = agingIntervalSeconds * 1000L;
        this.agingStep = agingStep;
        this.agingMaxBonus = agingMaxBonus;
    }

    public boolean enqueue(QueueEntry entry) {
        return entries.putIfAbsent(entry.getUuid(), entry) == null;
    }

    public QueueEntry remove(UUID uuid) {
        return entries.remove(uuid);
    }

    public boolean contains(UUID uuid) {
        return entries.containsKey(uuid);
    }

    public int size() {
        return entries.size();
    }

    public List<QueueEntry> snapshotOrdered(long nowMs) {
        List<QueueEntry> snapshot = new ArrayList<>(entries.values());
        snapshot.sort(Comparator
                .comparingInt((QueueEntry entry) -> effectiveWeight(entry, nowMs))
                .reversed()
                .thenComparingLong(QueueEntry::getJoinTimeMs));
        return snapshot;
    }

    public int position(UUID uuid, long nowMs) {
        List<QueueEntry> ordered = snapshotOrdered(nowMs);
        for (int i = 0; i < ordered.size(); i++) {
            if (ordered.get(i).getUuid().equals(uuid)) {
                return i + 1;
            }
        }
        return -1;
    }

    public int effectiveWeight(QueueEntry entry, long nowMs) {
        long waitingMs = Math.max(0, nowMs - entry.getJoinTimeMs());
        int bonusSteps = agingIntervalMs <= 0 ? 0 : (int) (waitingMs / agingIntervalMs);
        int bonus = Math.min(agingMaxBonus, bonusSteps * agingStep);
        return entry.getBaseWeight() + bonus;
    }
}
