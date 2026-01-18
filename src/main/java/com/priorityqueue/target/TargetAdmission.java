package com.priorityqueue.target;

import com.priorityqueue.core.ReservationKind;
import com.priorityqueue.core.TransferPayload;
import com.priorityqueue.crypto.SignatureUtil;
import com.priorityqueue.crypto.SignedPayloads;
import com.priorityqueue.util.JsonUtil;

import java.util.Optional;
import java.util.UUID;

public class TargetAdmission {
    private final SignedPayloads signedPayloads;
    private final ReservationManager reservationManager;

    public TargetAdmission(SignedPayloads signedPayloads, ReservationManager reservationManager) {
        this.signedPayloads = signedPayloads;
        this.reservationManager = reservationManager;
    }

    public AdmissionResult evaluatePayload(String payloadJson, long nowMs) {
        try {
            TransferPayload payload = JsonUtil.MAPPER.readValue(payloadJson, TransferPayload.class);
            if (!signedPayloads.verifyTimestamp(payload.getTs(), nowMs)) {
                return AdmissionResult.invalid("SKEW");
            }
            if (!signedPayloads.registerNonce(payload.getNonce(), nowMs)) {
                return AdmissionResult.invalid("NONCE_REPLAY");
            }
            if (!signedPayloads.verifySignature(SignatureUtil.canonicalTransfer(payload), payload.getSig())) {
                return AdmissionResult.invalid("SIG_INVALID");
            }
            UUID uuid = UUID.fromString(payload.getUuid());
            Optional<ReservationManager.Reservation> reservation = reservationManager.consume(payload.getToken(), uuid, nowMs);
            if (reservation.isEmpty()) {
                return AdmissionResult.invalid("TOKEN_INVALID");
            }
            return AdmissionResult.accept(reservation.get().kind());
        } catch (Exception e) {
            return AdmissionResult.invalid("INVALID");
        }
    }

    public record AdmissionResult(boolean allowed, String reason, ReservationKind kind) {
        public static AdmissionResult accept(ReservationKind kind) {
            return new AdmissionResult(true, "OK", kind);
        }

        public static AdmissionResult invalid(String reason) {
            return new AdmissionResult(false, reason, null);
        }
    }
}
