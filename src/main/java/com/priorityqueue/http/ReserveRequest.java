package com.priorityqueue.http;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.priorityqueue.core.ReservationKind;

public class ReserveRequest {
    @JsonProperty("uuid")
    private String uuid;

    @JsonProperty("user")
    private String user;

    @JsonProperty("weight")
    private int weight;

    @JsonProperty("kind")
    private ReservationKind kind;

    @JsonProperty("ts")
    private long ts;

    @JsonProperty("nonce")
    private String nonce;

    @JsonProperty("sig")
    private String sig;

    public String getUuid() {
        return uuid;
    }

    public void setUuid(String uuid) {
        this.uuid = uuid;
    }

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = user;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = weight;
    }

    public ReservationKind getKind() {
        return kind;
    }

    public void setKind(ReservationKind kind) {
        this.kind = kind;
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
