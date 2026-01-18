package com.priorityqueue.hub;

import com.priorityqueue.config.PriorityQueueConfig;
import com.priorityqueue.core.QueueEntry;
import com.priorityqueue.core.QueueManager;
import com.priorityqueue.core.ReservationKind;
import com.priorityqueue.core.TransferHistory;
import com.priorityqueue.core.TransferPayload;
import com.priorityqueue.core.TransferTracker;
import com.priorityqueue.crypto.SignatureUtil;
import com.priorityqueue.crypto.SignedPayloads;
import com.priorityqueue.http.ReserveRequest;
import com.priorityqueue.http.ReserveResponse;
import com.priorityqueue.http.StatusResponse;
import com.priorityqueue.util.JsonUtil;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HubController {
    private final PriorityQueueConfig config;
    private final QueueManager queueManager;
    private final TransferTracker transferTracker;
    private final TransferHistory transferHistory;
    private final SignedPayloads signedPayloads;
    private final HttpClient httpClient;
    private final Map<UUID, Long> lastMessageAt = new ConcurrentHashMap<>();
    private volatile long globalRetryUntilMs = 0L;
    private volatile boolean paused = false;

    public HubController(PriorityQueueConfig config, SignedPayloads signedPayloads) {
        this.config = config;
        this.queueManager = new QueueManager(
                config.getQueue().getAgingIntervalSeconds(),
                config.getQueue().getAgingStep(),
                config.getQueue().getAgingMaxBonus()
        );
        this.transferTracker = new TransferTracker(
                config.getHub().getTransferRetryBaseMs(),
                config.getHub().getTransferRetryMaxMs()
        );
        this.transferHistory = new TransferHistory(config.getHub().getEtaWindowSamples());
        this.signedPayloads = signedPayloads;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(config.getHub().getHttpTimeoutMs()))
                .build();
    }

    public void joinQueue(HubPlayer player, long nowMs) {
        int weight = computeWeight(player);
        boolean added = queueManager.enqueue(new QueueEntry(player.uuid(), player.username(), weight, nowMs));
        if (added) {
            sendMessage(player, "Joined the queue.");
        } else {
            sendMessage(player, "You are already in the queue.");
        }
    }

    public void leaveQueue(HubPlayer player) {
        queueManager.remove(player.uuid());
        sendMessage(player, "Left the queue.");
    }

    public void pollOnce(Map<UUID, HubPlayer> onlinePlayers, long nowMs) {
        if (paused || config.getHub().isPauseTransfers()) {
            return;
        }
        if (queueManager.size() == 0) {
            return;
        }
        if (nowMs < globalRetryUntilMs) {
            return;
        }
        StatusResponse status = fetchStatus(nowMs);
        if (status == null) {
            return;
        }
        int attempts = 0;
        for (QueueEntry entry : queueManager.snapshotOrdered(nowMs)) {
            if (attempts >= 5) {
                break;
            }
            HubPlayer player = onlinePlayers.get(entry.getUuid());
            if (player == null) {
                queueManager.remove(entry.getUuid());
                continue;
            }
            if (!transferTracker.canAttempt(entry.getUuid(), nowMs)) {
                continue;
            }
            ReservationKind kind = status.isCanPriorityJoin() && entry.getBaseWeight() > 0
                    ? ReservationKind.PRIORITY
                    : ReservationKind.PUBLIC;
            if (kind == ReservationKind.PUBLIC && !status.isCanPublicJoin()) {
                break;
            }
            ReserveResponse reserveResponse = requestReservation(entry, kind, nowMs);
            attempts++;
            if (reserveResponse == null) {
                transferTracker.markFailure(entry.getUuid(), nowMs);
                continue;
            }
            if (!reserveResponse.isOk()) {
                globalRetryUntilMs = nowMs + reserveResponse.getRetryAfterMs();
                transferTracker.markFailure(entry.getUuid(), nowMs);
                continue;
            }
            boolean transferred = transferPlayer(player, entry, kind, reserveResponse.getToken(), nowMs);
            if (transferred) {
                transferHistory.recordTransfer(nowMs);
                transferTracker.markSuccess(entry.getUuid());
                queueManager.remove(entry.getUuid());
            } else {
                transferTracker.markFailure(entry.getUuid(), nowMs);
            }
        }
    }

    public QueueStatus status(UUID uuid, long nowMs) {
        int position = queueManager.position(uuid, nowMs);
        long etaMs = transferHistory.estimateEtaMs(position, nowMs);
        return new QueueStatus(position, etaMs, queueManager.size());
    }

    public List<QueueEntry> snapshot(long nowMs) {
        return queueManager.snapshotOrdered(nowMs);
    }

    public boolean kickByName(String username) {
        for (QueueEntry entry : queueManager.snapshotOrdered(System.currentTimeMillis())) {
            if (entry.getUsername().equalsIgnoreCase(username)) {
                queueManager.remove(entry.getUuid());
                return true;
            }
        }
        return false;
    }

    public boolean forceTransfer(HubPlayer player, long nowMs) {
        QueueEntry entry = new QueueEntry(player.uuid(), player.username(), computeWeight(player), nowMs);
        queueManager.enqueue(entry);
        StatusResponse status = fetchStatus(nowMs);
        if (status == null) {
            return false;
        }
        ReservationKind kind = status.isCanPriorityJoin() && entry.getBaseWeight() > 0
                ? ReservationKind.PRIORITY
                : ReservationKind.PUBLIC;
        if (kind == ReservationKind.PUBLIC && !status.isCanPublicJoin()) {
            return false;
        }
        ReserveResponse reserveResponse = requestReservation(entry, kind, nowMs);
        if (reserveResponse == null || !reserveResponse.isOk()) {
            return false;
        }
        return transferPlayer(player, entry, kind, reserveResponse.getToken(), nowMs);
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    private StatusResponse fetchStatus(long nowMs) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(config.getHub().getStatusUrl()))
                    .timeout(Duration.ofMillis(config.getHub().getHttpTimeoutMs()))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            StatusResponse status = JsonUtil.MAPPER.readValue(response.body(), StatusResponse.class);
            if (!signedPayloads.verifyTimestamp(status.getTs(), nowMs)) {
                return null;
            }
            if (!signedPayloads.registerNonce(status.getNonce(), nowMs)) {
                return null;
            }
            if (!signedPayloads.verifySignature(SignatureUtil.canonicalStatus(status), status.getSig())) {
                return null;
            }
            return status;
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    private ReserveResponse requestReservation(QueueEntry entry, ReservationKind kind, long nowMs) {
        try {
            ReserveRequest requestBody = new ReserveRequest();
            requestBody.setUuid(entry.getUuid().toString());
            requestBody.setUser(entry.getUsername());
            requestBody.setWeight(entry.getBaseWeight());
            requestBody.setKind(kind);
            requestBody.setTs(nowMs);
            requestBody.setNonce(signedPayloads.newNonce());
            requestBody.setSig(signedPayloads.sign(SignatureUtil.canonicalReserveRequest(requestBody)));
            String body = JsonUtil.toJson(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(config.getHub().getReserveUrl()))
                    .timeout(Duration.ofMillis(config.getHub().getHttpTimeoutMs()))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            ReserveResponse reserveResponse = JsonUtil.MAPPER.readValue(response.body(), ReserveResponse.class);
            if (!signedPayloads.verifyTimestamp(reserveResponse.getTs(), nowMs)) {
                return null;
            }
            if (!signedPayloads.registerNonce(reserveResponse.getNonce(), nowMs)) {
                return null;
            }
            if (!signedPayloads.verifySignature(SignatureUtil.canonicalReserveResponse(reserveResponse), reserveResponse.getSig())) {
                return null;
            }
            return reserveResponse;
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    private boolean transferPlayer(HubPlayer player, QueueEntry entry, ReservationKind kind, String token, long nowMs) {
        try {
            TransferPayload payload = new TransferPayload();
            payload.setTs(nowMs);
            payload.setNonce(signedPayloads.newNonce());
            payload.setUuid(entry.getUuid().toString());
            payload.setUser(entry.getUsername());
            payload.setTarget("target");
            payload.setKind(kind);
            payload.setWeight(entry.getBaseWeight());
            payload.setToken(token);
            payload.setSig(signedPayloads.sign(SignatureUtil.canonicalTransfer(payload)));
            String payloadJson = JsonUtil.toJson(payload);
            player.referToServer(config.getHub().getTargetHost(), config.getHub().getTargetPort(), payloadJson);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private int computeWeight(HubPlayer player) {
        return config.getRanks().stream()
                .filter(rank -> player.hasPermission(rank.getPermission()))
                .mapToInt(PriorityQueueConfig.Rank::getWeight)
                .max()
                .orElse(0);
    }

    private void sendMessage(HubPlayer player, String message) {
        long nowMs = System.currentTimeMillis();
        long last = lastMessageAt.getOrDefault(player.uuid(), 0L);
        if (nowMs - last < config.getHub().getMessageCooldownMs()) {
            return;
        }
        lastMessageAt.put(player.uuid(), nowMs);
        player.sendMessage(message);
    }

    public record QueueStatus(int position, long etaMs, int total) {
    }

    public interface HubPlayer {
        UUID uuid();

        String username();

        boolean hasPermission(String permission);

        void sendMessage(String message);

        void referToServer(String host, int port, String payload);
    }
}
