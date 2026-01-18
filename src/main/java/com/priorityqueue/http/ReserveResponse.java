package com.priorityqueue.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReserveResponse {
    @JsonProperty("ok")
    private boolean ok;

    @JsonProperty("token")
    private String token;

    @JsonProperty("expiresAt")
    private Long expiresAt;

    @JsonProperty("retryAfterMs")
    private int retryAfterMs;

    @JsonProperty("reason")
    private String reason;

    @JsonProperty("ts")
    private long ts;

    @JsonProperty("nonce")
    private String nonce;

    @JsonProperty("sig")
    private String sig;

    public boolean isOk() {
        return ok;
    }

    public void setOk(boolean ok) {
        this.ok = ok;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Long getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Long expiresAt) {
        this.expiresAt = expiresAt;
    }

    public int getRetryAfterMs() {
        return retryAfterMs;
    }

    public void setRetryAfterMs(int retryAfterMs) {
        this.retryAfterMs = retryAfterMs;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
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
