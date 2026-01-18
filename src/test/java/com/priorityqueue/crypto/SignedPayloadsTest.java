package com.priorityqueue.crypto;

import com.priorityqueue.core.ReservationKind;
import com.priorityqueue.core.TransferPayload;
import com.priorityqueue.util.JsonUtil;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignedPayloadsTest {
    @Test
    void signsAndVerifiesPayload() throws Exception {
        NonceCache nonceCache = new NonceCache(60_000, 1000);
        SignedPayloads signedPayloads = new SignedPayloads(new HmacSigner("secret".getBytes(StandardCharsets.UTF_8)), 15_000, nonceCache);

        TransferPayload payload = new TransferPayload();
        payload.setTs(System.currentTimeMillis());
        payload.setNonce(signedPayloads.newNonce());
        payload.setUuid("00000000-0000-0000-0000-000000000001");
        payload.setUser("Tester");
        payload.setTarget("target");
        payload.setKind(ReservationKind.PUBLIC);
        payload.setWeight(0);
        payload.setToken("token");
        payload.setSig(signedPayloads.sign(SignatureUtil.canonicalTransfer(payload)));

        String json = JsonUtil.toJson(payload);
        TransferPayload parsed = JsonUtil.MAPPER.readValue(json, TransferPayload.class);

        assertTrue(signedPayloads.verifyTimestamp(parsed.getTs(), System.currentTimeMillis()));
        assertTrue(signedPayloads.registerNonce(parsed.getNonce(), System.currentTimeMillis()));
        assertTrue(signedPayloads.verifySignature(SignatureUtil.canonicalTransfer(parsed), parsed.getSig()));

        assertFalse(signedPayloads.registerNonce(parsed.getNonce(), System.currentTimeMillis()));
    }
}
