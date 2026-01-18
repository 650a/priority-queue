package com.priorityqueue.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QueueManagerTest {
    @Test
    void ordersByWeightThenJoinTime() {
        QueueManager manager = new QueueManager(20, 1, 20);
        long now = 1_000L;
        QueueEntry low = new QueueEntry(UUID.randomUUID(), "low", 0, now);
        QueueEntry high = new QueueEntry(UUID.randomUUID(), "high", 10, now + 1000);
        QueueEntry mid = new QueueEntry(UUID.randomUUID(), "mid", 5, now + 2000);

        manager.enqueue(low);
        manager.enqueue(high);
        manager.enqueue(mid);

        List<QueueEntry> ordered = manager.snapshotOrdered(now + 5000);
        assertEquals("high", ordered.get(0).getUsername());
        assertEquals("mid", ordered.get(1).getUsername());
        assertEquals("low", ordered.get(2).getUsername());
    }

    @Test
    void agingRaisesWeightOverTime() {
        QueueManager manager = new QueueManager(10, 2, 10);
        long start = 0L;
        QueueEntry low = new QueueEntry(UUID.randomUUID(), "low", 0, start);
        QueueEntry high = new QueueEntry(UUID.randomUUID(), "high", 5, start + 5000);
        manager.enqueue(low);
        manager.enqueue(high);

        long later = 60_000L;
        List<QueueEntry> ordered = manager.snapshotOrdered(later);
        assertEquals("low", ordered.get(0).getUsername());
    }
}
