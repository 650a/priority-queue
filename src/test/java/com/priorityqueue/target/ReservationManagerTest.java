package com.priorityqueue.target;

import com.priorityqueue.core.ReservationKind;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationManagerTest {
    @Test
    void grantsConsumesAndExpires() {
        ReservationManager manager = new ReservationManager(1000);
        UUID uuid = UUID.randomUUID();
        long now = 0L;

        ReservationManager.ReservationGrant grant = manager.grant(uuid, ReservationKind.PUBLIC, now);
        assertEquals(1, manager.activeCount(now));

        assertTrue(manager.consume(grant.token(), uuid, now).isPresent());
        assertEquals(0, manager.activeCount(now));

        ReservationManager.ReservationGrant grant2 = manager.grant(uuid, ReservationKind.PRIORITY, now);
        assertEquals(1, manager.activeCount(now));

        manager.cleanup(now + 2000);
        assertEquals(0, manager.activeCount(now + 2000));
    }
}
