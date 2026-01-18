package com.priorityqueue.crypto;

import com.priorityqueue.util.Base64Util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

public class HmacSigner {
    private final byte[] secret;

    public HmacSigner(byte[] secret) {
        this.secret = secret.clone();
    }

    public String sign(String canonical) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64Util.encode(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Unable to compute HMAC", e);
        }
    }

    public boolean verify(String canonical, String signature) {
        return sign(canonical).equals(signature);
    }
}
