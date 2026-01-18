package com.priorityqueue.crypto;

import com.priorityqueue.core.TokenPayload;
import com.priorityqueue.util.Base64Util;
import com.priorityqueue.util.JsonUtil;

import java.util.Objects;

public class TokenSigner {
    private final HmacSigner signer;
    private final NonceCache nonceCache;
    private final int tokenTtlSeconds;

    public TokenSigner(HmacSigner signer, NonceCache nonceCache, int tokenTtlSeconds) {
        this.signer = Objects.requireNonNull(signer, "signer");
        this.nonceCache = Objects.requireNonNull(nonceCache, "nonceCache");
        this.tokenTtlSeconds = tokenTtlSeconds;
    }

    public TokenPayload issue(String uuid, int priority, String target, long nowSec) {
        TokenPayload payload = new TokenPayload();
        payload.setUuid(uuid);
        payload.setIssuedAt(nowSec);
        payload.setExpiresAt(nowSec + tokenTtlSeconds);
        payload.setNonce(Base64Util.randomNonce(18));
        payload.setPriority(priority);
        payload.setTarget(target);
        payload.setSig(signer.sign(payload.canonicalJson()));
        return payload;
    }

    public VerificationResult verify(String payloadJson, String expectedUuid, long nowSec) {
        try {
            TokenPayload payload = JsonUtil.MAPPER.readValue(payloadJson, TokenPayload.class);
            if (!expectedUuid.equals(payload.getUuid())) {
                return VerificationResult.invalid("UUID_MISMATCH");
            }
            if (payload.getExpiresAt() < nowSec || payload.getIssuedAt() > nowSec + tokenTtlSeconds) {
                return VerificationResult.invalid("EXPIRED");
            }
            if (!signer.verify(payload.canonicalJson(), payload.getSig())) {
                return VerificationResult.invalid("BAD_SIG");
            }
            if (!nonceCache.register(payload.getNonce(), nowSec * 1000L)) {
                return VerificationResult.invalid("NONCE_REPLAY");
            }
            return VerificationResult.ok(payload);
        } catch (Exception e) {
            return VerificationResult.invalid("PARSE_ERROR");
        }
    }

    public record VerificationResult(boolean ok, String reason, TokenPayload payload) {
        public static VerificationResult ok(TokenPayload payload) {
            return new VerificationResult(true, "OK", payload);
        }

        public static VerificationResult invalid(String reason) {
            return new VerificationResult(false, reason, null);
        }
    }
}
