package com.priorityqueue.hub;

import com.priorityqueue.config.PriorityQueueConfig;
import com.priorityqueue.core.QueueEntry;
import com.priorityqueue.core.QueueManager;
import com.priorityqueue.core.TokenPayload;
import com.priorityqueue.crypto.TokenSigner;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HubController {
    private final PriorityQueueConfig config;
    private final QueueManager queueManager;
    private final TokenSigner tokenSigner;
    private final Map<UUID, Long> lastMessageAt = new ConcurrentHashMap<>();

    public HubController(PriorityQueueConfig config, TokenSigner tokenSigner) {
        this.config = config;
        this.queueManager = new QueueManager(20, 1, 20);
        this.tokenSigner = tokenSigner;
    }

    public void joinQueue(HubPlayer player, long nowMs) {
        int weight = computeWeight(player);
        boolean added = queueManager.enqueue(new QueueEntry(player.uuid(), player.username(), weight, nowMs));
        if (added) {
            sendMessage(player, format(config.getMessages().getQueued(), player.uuid(), nowMs));
        } else {
            sendMessage(player, format(config.getMessages().getQueued(), player.uuid(), nowMs));
        }
    }

    public void leaveQueue(HubPlayer player) {
        queueManager.remove(player.uuid());
        sendMessage(player, "Left the queue.");
    }

    public void drain(Map<UUID, HubPlayer> onlinePlayers, long nowMs) {
        int remaining = Math.max(1, config.getDrainPerSecond());
        for (QueueEntry entry : queueManager.snapshotOrdered(nowMs)) {
            if (remaining <= 0) {
                break;
            }
            HubPlayer player = onlinePlayers.get(entry.getUuid());
            if (player == null) {
                queueManager.remove(entry.getUuid());
                continue;
            }
            long nowSec = nowMs / 1000L;
            TokenPayload token = tokenSigner.issue(entry.getUuid().toString(), entry.getBaseWeight(), "anarchy", nowSec);
            player.sendMessage(config.getMessages().getSending());
            player.referToServer(config.getAnarchyHost(), config.getAnarchyPort(), tokenJson(token));
            remaining--;
        }
    }

    public QueueStatus status(UUID uuid, long nowMs) {
        int position = queueManager.position(uuid, nowMs);
        return new QueueStatus(position, queueManager.size());
    }

    public boolean isQueued(UUID uuid) {
        return queueManager.contains(uuid);
    }

    private String tokenJson(TokenPayload payload) {
        return com.priorityqueue.util.JsonUtil.toCompactJson(payload);
    }

    private int computeWeight(HubPlayer player) {
        int weight = config.getPriorities().stream()
                .filter(priority -> player.hasPermission(priority.getPermission()))
                .mapToInt(PriorityQueueConfig.Priority::getWeight)
                .max()
                .orElse(0);
        if (weight > 0) {
            return weight;
        }
        String uuid = player.uuid().toString();
        if (config.getFallbackUuids().getOwnerUuids().contains(uuid)) {
            return 100;
        }
        if (config.getFallbackUuids().getVipUuids().contains(uuid)) {
            return 50;
        }
        return 0;
    }

    private void sendMessage(HubPlayer player, String message) {
        long nowMs = System.currentTimeMillis();
        long last = lastMessageAt.getOrDefault(player.uuid(), 0L);
        if (nowMs - last < 2000L) {
            return;
        }
        lastMessageAt.put(player.uuid(), nowMs);
        player.sendMessage(message);
    }

    private String format(String template, UUID uuid, long nowMs) {
        QueueStatus status = status(uuid, nowMs);
        return template
                .replace("{pos}", String.valueOf(status.position()))
                .replace("{size}", String.valueOf(status.total()));
    }

    public record QueueStatus(int position, int total) {
    }

    public interface HubPlayer {
        UUID uuid();

        String username();

        boolean hasPermission(String permission);

        void sendMessage(String message);

        void referToServer(String host, int port, String payload);
    }
}
