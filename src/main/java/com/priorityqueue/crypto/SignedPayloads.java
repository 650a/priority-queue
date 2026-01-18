package com.priorityqueue.crypto;

import com.priorityqueue.util.Base64Url;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class SignedPayloads {
    private final HmacSigner signer;
    private final long allowedSkewMs;
    private final NonceCache nonceCache;

    public SignedPayloads(HmacSigner signer, long allowedSkewMs, NonceCache nonceCache) {
        this.signer = Objects.requireNonNull(signer, "signer");
        this.allowedSkewMs = allowedSkewMs;
        this.nonceCache = Objects.requireNonNull(nonceCache, "nonceCache");
    }

    public String newNonce() {
        return Base64Url.randomToken(18);
    }

    public boolean verifyTimestamp(long ts, long nowMs) {
        return Math.abs(nowMs - ts) <= allowedSkewMs;
    }

    public boolean registerNonce(String nonce, long nowMs) {
        return nonceCache.register(nonce, nowMs);
    }

    public boolean verifySignature(String canonical, String signature) {
        return signer.verify(canonical, signature);
    }

    public String sign(String canonical) {
        return signer.sign(canonical);
    }

    public static String bytesToSecret(String secret) {
        return Base64Url.encode(secret.getBytes(StandardCharsets.UTF_8));
    }
}
