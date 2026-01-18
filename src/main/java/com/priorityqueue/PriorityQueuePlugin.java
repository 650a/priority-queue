package com.priorityqueue;

import com.priorityqueue.config.ConfigProvider;
import com.priorityqueue.config.PriorityQueueConfig;
import com.priorityqueue.crypto.HmacSigner;
import com.priorityqueue.crypto.NonceCache;
import com.priorityqueue.crypto.TokenSigner;
import com.priorityqueue.hub.HubController;
import com.priorityqueue.target.GateController;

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
    private GateController gateController;
    private ScheduledExecutorService scheduler;

    public void onEnable() {
        ConfigProvider configProvider = new ConfigProvider(Path.of("mods/PriorityQueue"));
        config = configProvider.withConfig("config", PriorityQueueConfig.CODEC);

        TokenSigner tokenSigner = new TokenSigner(
                new HmacSigner(config.getSharedSecret().getBytes(StandardCharsets.UTF_8)),
                new NonceCache(config.getTokenTtlSeconds() * 1000L, 5000),
                config.getTokenTtlSeconds()
        );

        if (config.getMode() == PriorityQueueConfig.Mode.HUB) {
            hubController = new HubController(config, tokenSigner);
            scheduler = Executors.newSingleThreadScheduledExecutor();
            scheduler.scheduleAtFixedRate(() -> {
                long nowMs = System.currentTimeMillis();
                hubController.drain(HubPlayerRegistry.snapshot(), nowMs);
            }, 1000, 1000, TimeUnit.MILLISECONDS);
        } else {
            gateController = new GateController(config, tokenSigner, new GateStateTracker());
        }
    }

    public void onDisable() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    public GateController getGateController() {
        return gateController;
    }

    public HubController getHubController() {
        return hubController;
    }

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

    public static class GateStateTracker implements GateController.GateState {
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
