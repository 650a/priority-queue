package com.priorityqueue;

import com.priorityqueue.config.ConfigProvider;
import com.priorityqueue.config.PriorityQueueConfig;
import com.priorityqueue.crypto.HmacSigner;
import com.priorityqueue.crypto.NonceCache;
import com.priorityqueue.crypto.SignedPayloads;
import com.priorityqueue.hub.HubController;
import com.priorityqueue.target.TargetController;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class PriorityQueuePlugin {
    private PriorityQueueConfig config;
    private HubController hubController;
    private TargetController targetController;
    private ScheduledExecutorService scheduler;

    public void onEnable() {
        ConfigProvider configProvider = new ConfigProvider(Path.of("config"));
        config = configProvider.withConfig("PriorityQueue", PriorityQueueConfig.CODEC);
        config.ensureSecret();

        if (config.getMode() == PriorityQueueConfig.Mode.HUB) {
            startHub();
        } else {
            startTarget();
        }
    }

    public void onDisable() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
        if (targetController != null) {
            targetController.stop();
        }
    }

    private void startHub() {
        NonceCache nonceCache = new NonceCache(config.getTarget().getNonceTtlMs(), config.getTarget().getNonceCacheSize());
        SignedPayloads signedPayloads = new SignedPayloads(
                new HmacSigner(config.getSecurity().getSharedSecret().getBytes(StandardCharsets.UTF_8)),
                config.getTarget().getAllowedSkewMs(),
                nonceCache
        );
        hubController = new HubController(config, signedPayloads);
        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            long nowMs = System.currentTimeMillis();
            hubController.pollOnce(HubPlayerRegistry.snapshot(), nowMs);
        }, 0, config.getHub().getPollIntervalMs(), TimeUnit.MILLISECONDS);
    }

    private void startTarget() {
        targetController = new TargetController(config, new TargetStateTracker());
        targetController.start();
    }

    // Placeholder registry for Hytale player objects.
    public static class HubPlayerRegistry {
        private static final Map<UUID, HubController.HubPlayer> PLAYERS = new ConcurrentHashMap<>();

        public static Map<UUID, HubController.HubPlayer> snapshot() {
            return Map.copyOf(PLAYERS);
        }

        public static void register(HubController.HubPlayer player) {
            PLAYERS.put(player.uuid(), player);
        }

        public static void unregister(UUID uuid) {
            PLAYERS.remove(uuid);
        }
    }

    // Placeholder state tracker for target online count.
    public static class TargetStateTracker implements TargetController.TargetState {
        private volatile int onlinePlayers = 0;

        @Override
        public int onlinePlayers() {
            return onlinePlayers;
        }

        public void setOnlinePlayers(int onlinePlayers) {
            this.onlinePlayers = onlinePlayers;
        }
    }
}
