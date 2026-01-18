package com.priorityqueue.crypto;

import com.priorityqueue.core.TransferPayload;
import com.priorityqueue.http.ReserveRequest;
import com.priorityqueue.http.ReserveResponse;
import com.priorityqueue.http.StatusResponse;

public final class SignatureUtil {
    private SignatureUtil() {
    }

    public static String canonicalStatus(StatusResponse response) {
        return response.getOnline() + "\n"
                + response.getMaxHard() + "\n"
                + response.getReservedSlots() + "\n"
                + response.getPublicCap() + "\n"
                + response.getActiveReservations() + "\n"
                + response.isCanPublicJoin() + "\n"
                + response.isCanPriorityJoin() + "\n"
                + response.getTs() + "\n"
                + response.getNonce();
    }

    public static String canonicalReserveRequest(ReserveRequest request) {
        return request.getUuid() + "\n"
                + request.getUser() + "\n"
                + request.getWeight() + "\n"
                + request.getKind() + "\n"
                + request.getTs() + "\n"
                + request.getNonce();
    }

    public static String canonicalReserveResponse(ReserveResponse response) {
        return response.isOk() + "\n"
                + safe(response.getToken()) + "\n"
                + safe(response.getExpiresAt()) + "\n"
                + response.getRetryAfterMs() + "\n"
                + safe(response.getReason()) + "\n"
                + response.getTs() + "\n"
                + response.getNonce();
    }

    public static String canonicalTransfer(TransferPayload payload) {
        return payload.getVersion() + "\n"
                + payload.getTs() + "\n"
                + payload.getNonce() + "\n"
                + payload.getUuid() + "\n"
                + payload.getUser() + "\n"
                + payload.getTarget() + "\n"
                + payload.getKind() + "\n"
                + payload.getWeight() + "\n"
                + payload.getToken();
    }

    private static String safe(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
