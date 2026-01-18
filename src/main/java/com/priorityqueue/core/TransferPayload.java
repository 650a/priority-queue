package com.priorityqueue.core;

import com.fasterxml.jackson.annotation.JsonProperty;

public class TransferPayload {
    @JsonProperty("v")
    private int version = 1;

    @JsonProperty("ts")
    private long ts;

    @JsonProperty("nonce")
    private String nonce;

    @JsonProperty("uuid")
    private String uuid;

    @JsonProperty("user")
    private String user;

    @JsonProperty("target")
    private String target;

    @JsonProperty("kind")
    private ReservationKind kind;

    @JsonProperty("w")
    private int weight;

    @JsonProperty("token")
    private String token;

    @JsonProperty("sig")
    private String sig;

    public int getVersion() {
        return version;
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

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public ReservationKind getKind() {
        return kind;
    }

    public void setKind(ReservationKind kind) {
        this.kind = kind;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = weight;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getSig() {
        return sig;
    }

    public void setSig(String sig) {
        this.sig = sig;
    }
}
