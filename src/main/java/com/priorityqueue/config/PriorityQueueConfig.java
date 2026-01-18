package com.priorityqueue.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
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
        GATE
    }

    @JsonProperty("mode")
    private Mode mode = Mode.HUB;

    @JsonProperty("anarchyHost")
    private String anarchyHost = "127.0.0.1";

    @JsonProperty("anarchyPort")
    private int anarchyPort = 5521;

    @JsonProperty("hubHost")
    private String hubHost = "127.0.0.1";

    @JsonProperty("hubPort")
    private int hubPort = 5520;

    @JsonProperty("sharedSecret")
    private String sharedSecret = "CHANGE_ME_LONG_RANDOM";

    @JsonProperty("tokenTtlSeconds")
    private int tokenTtlSeconds = 30;

    @JsonProperty("drainPerSecond")
    private int drainPerSecond = 1;

    @JsonProperty("allowDirectConnect")
    private boolean allowDirectConnect = false;

    @JsonProperty("softCap")
    private int softCap = 40;

    @JsonProperty("hardCap")
    private int hardCap = 50;

    @JsonProperty("messages")
    private Messages messages = new Messages();

    @JsonProperty("priorities")
    private List<Priority> priorities = new ArrayList<>();

    @JsonProperty("fallbackUuids")
    private FallbackUuids fallbackUuids = new FallbackUuids();

    public Mode getMode() {
        return mode;
    }

    public String getAnarchyHost() {
        return anarchyHost;
    }

    public int getAnarchyPort() {
        return anarchyPort;
    }

    public String getHubHost() {
        return hubHost;
    }

    public int getHubPort() {
        return hubPort;
    }

    public String getSharedSecret() {
        return sharedSecret;
    }

    public int getTokenTtlSeconds() {
        return tokenTtlSeconds;
    }

    public int getDrainPerSecond() {
        return drainPerSecond;
    }

    public boolean isAllowDirectConnect() {
        return allowDirectConnect;
    }

    public int getSoftCap() {
        return softCap;
    }

    public int getHardCap() {
        return hardCap;
    }

    public Messages getMessages() {
        return messages;
    }

    public List<Priority> getPriorities() {
        return priorities;
    }

    public FallbackUuids getFallbackUuids() {
        return fallbackUuids;
    }

    private static PriorityQueueConfig defaults() {
        PriorityQueueConfig config = new PriorityQueueConfig();
        config.priorities.add(new Priority("rank.owner", 100));
        config.priorities.add(new Priority("rank.vip", 50));
        config.priorities.add(new Priority("rank.default", 0));
        return config;
    }

    public static class Messages {
        @JsonProperty("queued")
        private String queued = "Queued for Anarchy. Position: {pos}/{size}";

        @JsonProperty("sending")
        private String sending = "Sending you to Anarchy...";

        @JsonProperty("bounced")
        private String bounced = "Anarchy is busy. You're still queued. Position: {pos}/{size}";

        public String getQueued() {
            return queued;
        }

        public String getSending() {
            return sending;
        }

        public String getBounced() {
            return bounced;
        }
    }

    public static class Priority {
        @JsonProperty("permission")
        private final String permission;

        @JsonProperty("weight")
        private final int weight;

        @JsonCreator
        public Priority(@JsonProperty("permission") String permission, @JsonProperty("weight") int weight) {
            this.permission = permission;
            this.weight = weight;
        }

        public String getPermission() {
            return permission;
        }

        public int getWeight() {
            return weight;
        }
    }

    public static class FallbackUuids {
        @JsonProperty("ownerUuids")
        private List<String> ownerUuids = new ArrayList<>();

        @JsonProperty("vipUuids")
        private List<String> vipUuids = new ArrayList<>();

        public List<String> getOwnerUuids() {
            return ownerUuids;
        }

        public List<String> getVipUuids() {
            return vipUuids;
        }
    }
}
