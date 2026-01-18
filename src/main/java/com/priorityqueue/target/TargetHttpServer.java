package com.priorityqueue.target;

import com.priorityqueue.core.ReservationKind;
import com.priorityqueue.crypto.SignatureUtil;
import com.priorityqueue.crypto.SignedPayloads;
import com.priorityqueue.http.ReserveRequest;
import com.priorityqueue.http.ReserveResponse;
import com.priorityqueue.http.StatusResponse;
import com.priorityqueue.util.JsonUtil;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.Executors;

public class TargetHttpServer {
    private final SignedPayloads signedPayloads;
    private final ReservationManager reservationManager;
    private final TargetStateProvider stateProvider;
    private final TargetCapacityProvider capacityProvider;
    private final long allowedSkewMs;
    private final int defaultRetryAfterMs;
    private HttpServer server;

    public TargetHttpServer(
            SignedPayloads signedPayloads,
            ReservationManager reservationManager,
            TargetStateProvider stateProvider,
            TargetCapacityProvider capacityProvider,
            long allowedSkewMs,
            int defaultRetryAfterMs
    ) {
        this.signedPayloads = signedPayloads;
        this.reservationManager = reservationManager;
        this.stateProvider = stateProvider;
        this.capacityProvider = capacityProvider;
        this.allowedSkewMs = allowedSkewMs;
        this.defaultRetryAfterMs = defaultRetryAfterMs;
    }

    public void start(String host, int port) {
        try {
            server = HttpServer.create(new InetSocketAddress(host, port), 0);
            server.createContext("/pq/status", this::handleStatus);
            server.createContext("/pq/reserve", this::handleReserve);
            server.setExecutor(Executors.newFixedThreadPool(2));
            server.start();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start HTTP server", e);
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handleStatus(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }
        long nowMs = System.currentTimeMillis();
        TargetCapacity capacity = capacityProvider.currentCapacity(nowMs);
        StatusResponse response = new StatusResponse();
        response.setOnline(stateProvider.onlinePlayers());
        response.setMaxHard(capacity.maxHard());
        response.setReservedSlots(capacity.reservedSlots());
        response.setPublicCap(capacity.publicCap());
        response.setActiveReservations(capacity.activeReservations());
        response.setCanPublicJoin(capacity.canPublicJoin());
        response.setCanPriorityJoin(capacity.canPriorityJoin());
        response.setTs(nowMs);
        response.setNonce(signedPayloads.newNonce());
        response.setSig(signedPayloads.sign(SignatureUtil.canonicalStatus(response)));
        writeJson(exchange, 200, response);
    }

    private void handleReserve(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }
        long nowMs = System.currentTimeMillis();
        ReserveRequest request = JsonUtil.MAPPER.readValue(exchange.getRequestBody(), ReserveRequest.class);
        ReserveResponse response = new ReserveResponse();
        response.setTs(nowMs);
        response.setNonce(signedPayloads.newNonce());

        if (!signedPayloads.verifyTimestamp(request.getTs(), nowMs) || !signedPayloads.registerNonce(request.getNonce(), nowMs)) {
            response.setOk(false);
            response.setReason("INVALID");
            response.setRetryAfterMs(defaultRetryAfterMs);
            response.setSig(signedPayloads.sign(SignatureUtil.canonicalReserveResponse(response)));
            writeJson(exchange, 400, response);
            return;
        }

        if (!signedPayloads.verifySignature(SignatureUtil.canonicalReserveRequest(request), request.getSig())) {
            response.setOk(false);
            response.setReason("INVALID");
            response.setRetryAfterMs(defaultRetryAfterMs);
            response.setSig(signedPayloads.sign(SignatureUtil.canonicalReserveResponse(response)));
            writeJson(exchange, 403, response);
            return;
        }

        TargetCapacity capacity = capacityProvider.currentCapacity(nowMs);
        boolean allowed = request.getKind() == ReservationKind.PRIORITY ? capacity.canPriorityJoin() : capacity.canPublicJoin();
        if (!allowed) {
            response.setOk(false);
            response.setReason("FULL");
            response.setRetryAfterMs(defaultRetryAfterMs);
            response.setSig(signedPayloads.sign(SignatureUtil.canonicalReserveResponse(response)));
            writeJson(exchange, 200, response);
            return;
        }

        UUID uuid = UUID.fromString(request.getUuid());
        ReservationManager.ReservationGrant grant = reservationManager.grant(uuid, request.getKind(), nowMs);
        response.setOk(true);
        response.setToken(grant.token());
        response.setExpiresAt(grant.expiresAt());
        response.setRetryAfterMs(0);
        response.setSig(signedPayloads.sign(SignatureUtil.canonicalReserveResponse(response)));
        writeJson(exchange, 200, response);
    }

    private void writeJson(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] payload = JsonUtil.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, payload.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(payload);
        }
    }

    public interface TargetStateProvider {
        int onlinePlayers();
    }

    public interface TargetCapacityProvider {
        TargetCapacity currentCapacity(long nowMs);
    }
}
