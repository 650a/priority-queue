package com.priorityqueue.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.priorityqueue.util.Base64Url;
import com.priorityqueue.util.JsonUtil;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PriorityQueueConfig {
    public static final ConfigCodec<PriorityQueueConfig> CODEC = new ConfigCodec<>() {
        @Override
        public PriorityQueueConfig defaultValue() {
            return PriorityQueueConfig.defaults();
        }

        @Override
        public PriorityQueueConfig decode(Path path) throws IOException {
            return JsonUtil.MAPPER.readValue(path.toFile(), PriorityQueueConfig.class);
        }

        @Override
        public void encode(Path path, PriorityQueueConfig value) throws IOException {
            JsonUtil.MAPPER.writeValue(path.toFile(), value);
        }
    };

    public enum Mode {
        HUB,
        TARGET
    }

    @JsonProperty("Mode")
    private Mode mode = Mode.HUB;

    @JsonProperty("Security")
    private Security security = new Security();

    @JsonProperty("Hub")
    private Hub hub = new Hub();

    @JsonProperty("Target")
    private Target target = new Target();

    @JsonProperty("Queue")
    private Queue queue = new Queue();

    @JsonProperty("Ranks")
    private List<Rank> ranks = new ArrayList<>();

    @JsonProperty("Permissions")
    private Permissions permissions = new Permissions();

    public Mode getMode() {
        return mode;
    }

    public Security getSecurity() {
        return security;
    }

    public Hub getHub() {
        return hub;
    }

    public Target getTarget() {
        return target;
    }

    public Queue getQueue() {
        return queue;
    }

    public List<Rank> getRanks() {
        return ranks;
    }

    public Permissions getPermissions() {
        return permissions;
    }

    public void ensureSecret() {
        if (security.sharedSecret == null || security.sharedSecret.isBlank() || "CHANGE_ME".equals(security.sharedSecret)) {
            security.sharedSecret = Base64Url.randomToken(32);
        }
    }

    private static PriorityQueueConfig defaults() {
        PriorityQueueConfig config = new PriorityQueueConfig();
        config.security.sharedSecret = "CHANGE_ME";
        config.ranks.add(new Rank("owner", 100, "rank.owner"));
        config.ranks.add(new Rank("vip", 50, "rank.vip"));
        config.ranks.add(new Rank("default", 0, "rank.default"));
        config.permissions.bypassPermissions.add("priorityqueue.bypass");
        return config;
    }

    public static class Security {
        @JsonProperty("SharedSecret")
        private String sharedSecret = "CHANGE_ME";

        public String getSharedSecret() {
            return sharedSecret;
        }
    }

    public static class Hub {
        @JsonProperty("TargetHost")
        private String targetHost = "127.0.0.1";

        @JsonProperty("TargetPort")
        private int targetPort = 25566;

        @JsonProperty("HubHost")
        private String hubHost = "127.0.0.1";

        @JsonProperty("HubPort")
        private int hubPort = 25565;

        @JsonProperty("PollIntervalMs")
        private long pollIntervalMs = 1500L;

        @JsonProperty("TransferRetryBaseMs")
        private long transferRetryBaseMs = 1500L;

        @JsonProperty("TransferRetryMaxMs")
        private long transferRetryMaxMs = 15000L;

        @JsonProperty("PauseTransfers")
        private boolean pauseTransfers = false;

        @JsonProperty("EtaWindowSamples")
        private int etaWindowSamples = 30;

        @JsonProperty("MessageCooldownMs")
        private long messageCooldownMs = 3000L;

        @JsonProperty("StatusUrl")
        private String statusUrl = "http://127.0.0.1:9010/pq/status";

        @JsonProperty("ReserveUrl")
        private String reserveUrl = "http://127.0.0.1:9010/pq/reserve";

        @JsonProperty("HttpTimeoutMs")
        private long httpTimeoutMs = 1200L;

        public String getTargetHost() {
            return targetHost;
        }

        public int getTargetPort() {
            return targetPort;
        }

        public String getHubHost() {
            return hubHost;
        }

        public int getHubPort() {
            return hubPort;
        }

        public long getPollIntervalMs() {
            return pollIntervalMs;
        }

        public long getTransferRetryBaseMs() {
            return transferRetryBaseMs;
        }

        public long getTransferRetryMaxMs() {
            return transferRetryMaxMs;
        }

        public boolean isPauseTransfers() {
            return pauseTransfers;
        }

        public int getEtaWindowSamples() {
            return etaWindowSamples;
        }

        public long getMessageCooldownMs() {
            return messageCooldownMs;
        }

        public String getStatusUrl() {
            return statusUrl;
        }

        public String getReserveUrl() {
            return reserveUrl;
        }

        public long getHttpTimeoutMs() {
            return httpTimeoutMs;
        }
    }

    public static class Target {
        @JsonProperty("MaxPlayersHard")
        private int maxPlayersHard = 60;

        @JsonProperty("ReservedSlots")
        private int reservedSlots = 10;

        @JsonProperty("RedirectDirectToHub")
        private boolean redirectDirectToHub = true;

        @JsonProperty("AllowedSkewMs")
        private long allowedSkewMs = 15000L;

        @JsonProperty("NonceTtlMs")
        private long nonceTtlMs = 60000L;

        @JsonProperty("NonceCacheSize")
        private int nonceCacheSize = 20000;

        @JsonProperty("ReservationTtlMs")
        private long reservationTtlMs = 15000L;

        @JsonProperty("CleanupIntervalMs")
        private long cleanupIntervalMs = 1000L;

        @JsonProperty("HttpStatus")
        private HttpStatus httpStatus = new HttpStatus();

        @JsonProperty("StrictMaxHardCap")
        private boolean strictMaxHardCap = true;

        public int getMaxPlayersHard() {
            return maxPlayersHard;
        }

        public int getReservedSlots() {
            return reservedSlots;
        }

        public boolean isRedirectDirectToHub() {
            return redirectDirectToHub;
        }

        public long getAllowedSkewMs() {
            return allowedSkewMs;
        }

        public long getNonceTtlMs() {
            return nonceTtlMs;
        }

        public int getNonceCacheSize() {
            return nonceCacheSize;
        }

        public long getReservationTtlMs() {
            return reservationTtlMs;
        }

        public long getCleanupIntervalMs() {
            return cleanupIntervalMs;
        }

        public HttpStatus getHttpStatus() {
            return httpStatus;
        }

        public boolean isStrictMaxHardCap() {
            return strictMaxHardCap;
        }
    }

    public static class HttpStatus {
        @JsonProperty("Enabled")
        private boolean enabled = true;

        @JsonProperty("BindHost")
        private String bindHost = "0.0.0.0";

        @JsonProperty("BindPort")
        private int bindPort = 9010;

        public boolean isEnabled() {
            return enabled;
        }

        public String getBindHost() {
            return bindHost;
        }

        public int getBindPort() {
            return bindPort;
        }
    }

    public static class Queue {
        @JsonProperty("AgingIntervalSeconds")
        private long agingIntervalSeconds = 20L;

        @JsonProperty("AgingStep")
        private int agingStep = 1;

        @JsonProperty("AgingMaxBonus")
        private int agingMaxBonus = 20;

        public long getAgingIntervalSeconds() {
            return agingIntervalSeconds;
        }

        public int getAgingStep() {
            return agingStep;
        }

        public int getAgingMaxBonus() {
            return agingMaxBonus;
        }
    }

    public static class Rank {
        @JsonProperty("Name")
        private String name;

        @JsonProperty("Weight")
        private int weight;

        @JsonProperty("Permission")
        private String permission;

        public Rank() {
        }

        public Rank(String name, int weight, String permission) {
            this.name = name;
            this.weight = weight;
            this.permission = permission;
        }

        public String getName() {
            return name;
        }

        public int getWeight() {
            return weight;
        }

        public String getPermission() {
            return permission;
        }
    }

    public static class Permissions {
        @JsonProperty("AdminPermission")
        private String adminPermission = "priorityqueue.admin";

        @JsonProperty("BypassPermissions")
        private List<String> bypassPermissions = new ArrayList<>();

        public String getAdminPermission() {
            return adminPermission;
        }

        public List<String> getBypassPermissions() {
            return bypassPermissions;
        }
    }
}
