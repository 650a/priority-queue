package com.priorityqueue.target;

import com.priorityqueue.core.ReservationKind;
import com.priorityqueue.util.Base64Url;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class ReservationManager {
    private final Map<String, Reservation> tokens = new HashMap<>();
    private final long ttlMs;

    public ReservationManager(long ttlMs) {
        this.ttlMs = ttlMs;
    }

    public synchronized ReservationGrant grant(UUID uuid, ReservationKind kind, long nowMs) {
        String token = Base64Url.randomToken(24);
        long expiresAt = nowMs + ttlMs;
        tokens.put(token, new Reservation(token, uuid, kind, expiresAt));
        return new ReservationGrant(token, expiresAt);
    }

    public synchronized Optional<Reservation> consume(String token, UUID uuid, long nowMs) {
        cleanup(nowMs);
        Reservation reservation = tokens.get(token);
        if (reservation == null) {
            return Optional.empty();
        }
        if (reservation.expiresAt() <= nowMs) {
            tokens.remove(token);
            return Optional.empty();
        }
        if (!reservation.uuid().equals(uuid)) {
            return Optional.empty();
        }
        tokens.remove(token);
        return Optional.of(reservation);
    }

    public synchronized int activeCount(long nowMs) {
        cleanup(nowMs);
        return tokens.size();
    }

    public synchronized void cleanup(long nowMs) {
        tokens.values().removeIf(reservation -> reservation.expiresAt() <= nowMs);
    }

    public record Reservation(String token, UUID uuid, ReservationKind kind, long expiresAt) {
    }

    public record ReservationGrant(String token, long expiresAt) {
    }
}
