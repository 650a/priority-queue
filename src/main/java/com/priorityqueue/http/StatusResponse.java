package com.priorityqueue.http;

import com.fasterxml.jackson.annotation.JsonProperty;

public class StatusResponse {
    @JsonProperty("online")
    private int online;

    @JsonProperty("maxHard")
    private int maxHard;

    @JsonProperty("reservedSlots")
    private int reservedSlots;

    @JsonProperty("publicCap")
    private int publicCap;

    @JsonProperty("activeReservations")
    private int activeReservations;

    @JsonProperty("canPublicJoin")
    private boolean canPublicJoin;

    @JsonProperty("canPriorityJoin")
    private boolean canPriorityJoin;

    @JsonProperty("ts")
    private long ts;

    @JsonProperty("nonce")
    private String nonce;

    @JsonProperty("sig")
    private String sig;

    public int getOnline() {
        return online;
    }

    public void setOnline(int online) {
        this.online = online;
    }

    public int getMaxHard() {
        return maxHard;
    }

    public void setMaxHard(int maxHard) {
        this.maxHard = maxHard;
    }

    public int getReservedSlots() {
        return reservedSlots;
    }

    public void setReservedSlots(int reservedSlots) {
        this.reservedSlots = reservedSlots;
    }

    public int getPublicCap() {
        return publicCap;
    }

    public void setPublicCap(int publicCap) {
        this.publicCap = publicCap;
    }

    public int getActiveReservations() {
        return activeReservations;
    }

    public void setActiveReservations(int activeReservations) {
        this.activeReservations = activeReservations;
    }

    public boolean isCanPublicJoin() {
        return canPublicJoin;
    }

    public void setCanPublicJoin(boolean canPublicJoin) {
        this.canPublicJoin = canPublicJoin;
    }

    public boolean isCanPriorityJoin() {
        return canPriorityJoin;
    }

    public void setCanPriorityJoin(boolean canPriorityJoin) {
        this.canPriorityJoin = canPriorityJoin;
    }

    public long getTs() {
        return ts;
    }

    public void setTs(long ts) {
        this.ts = ts;
    }

    public String getNonce() {
        return nonce;
    }

    public void setNonce(String nonce) {
        this.nonce = nonce;
    }

    public String getSig() {
        return sig;
    }

    public void setSig(String sig) {
        this.sig = sig;
    }
}
