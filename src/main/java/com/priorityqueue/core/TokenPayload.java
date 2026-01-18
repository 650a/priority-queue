package com.priorityqueue.core;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.priorityqueue.util.JsonUtil;

import java.util.LinkedHashMap;
import java.util.Map;

public class TokenPayload {
    @JsonProperty("uuid")
    private String uuid;

    @JsonProperty("issuedAt")
    private long issuedAt;

    @JsonProperty("expiresAt")
    private long expiresAt;

    @JsonProperty("nonce")
    private String nonce;

    @JsonProperty("priority")
    private int priority;

    @JsonProperty("target")
    private String target;

    @JsonProperty("sig")
    private String sig;

    public String getUuid() {
        return uuid;
    }

    public void setUuid(String uuid) {
        this.uuid = uuid;
    }

    public long getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(long issuedAt) {
        this.issuedAt = issuedAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(long expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getNonce() {
        return nonce;
    }

    public void setNonce(String nonce) {
        this.nonce = nonce;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public String getSig() {
        return sig;
    }

    public void setSig(String sig) {
        this.sig = sig;
    }

    public String canonicalJson() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("uuid", uuid);
        values.put("issuedAt", issuedAt);
        values.put("expiresAt", expiresAt);
        values.put("nonce", nonce);
        values.put("priority", priority);
        values.put("target", target);
        return JsonUtil.toCompactJson(values);
    }
}
