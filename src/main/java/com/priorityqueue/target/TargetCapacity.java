package com.priorityqueue.target;

public record TargetCapacity(int online, int maxHard, int reservedSlots, int activeReservations) {
    public int publicCap() {
        return Math.max(0, maxHard - reservedSlots);
    }

    public boolean canPublicJoin() {
        return online + activeReservations < publicCap();
    }

    public boolean canPriorityJoin() {
        return online + activeReservations < maxHard;
    }
}
