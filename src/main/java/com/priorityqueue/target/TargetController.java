package com.priorityqueue.target;

import com.priorityqueue.config.PriorityQueueConfig;
import com.priorityqueue.core.ReservationKind;
import com.priorityqueue.crypto.HmacSigner;
import com.priorityqueue.crypto.NonceCache;
import com.priorityqueue.crypto.SignedPayloads;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class TargetController implements TargetHttpServer.TargetStateProvider, TargetHttpServer.TargetCapacityProvider {
    private final PriorityQueueConfig config;
    private final ReservationManager reservationManager;
    private final SignedPayloads signedPayloads;
    private final TargetHttpServer httpServer;
    private final TargetAdmission admission;
    private final TargetState state;
    private final NonceCache nonceCache;
    private ScheduledExecutorService scheduler;

    public TargetController(PriorityQueueConfig config, TargetState state) {
        this.config = config;
        this.state = state;
        this.nonceCache = new NonceCache(config.getTarget().getNonceTtlMs(), config.getTarget().getNonceCacheSize());
        this.signedPayloads = new SignedPayloads(
                new HmacSigner(config.getSecurity().getSharedSecret().getBytes(StandardCharsets.UTF_8)),
                config.getTarget().getAllowedSkewMs(),
                this.nonceCache
        );
        this.reservationManager = new ReservationManager(config.getTarget().getReservationTtlMs());
        this.admission = new TargetAdmission(signedPayloads, reservationManager);
        this.httpServer = new TargetHttpServer(
                signedPayloads,
                reservationManager,
                this,
                this,
                config.getTarget().getAllowedSkewMs(),
                (int) config.getHub().getPollIntervalMs()
        );
    }

    public void start() {
        if (config.getTarget().getHttpStatus().isEnabled()) {
            httpServer.start(config.getTarget().getHttpStatus().getBindHost(), config.getTarget().getHttpStatus().getBindPort());
        }
        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(
                () -> reservationManager.cleanup(System.currentTimeMillis()),
                config.getTarget().getCleanupIntervalMs(),
                config.getTarget().getCleanupIntervalMs(),
                TimeUnit.MILLISECONDS
        );
    }

    public void stop() {
        httpServer.stop();
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    public AdmissionDecision evaluateJoin(TargetPlayer player, String payloadJson, long nowMs) {
        if (hasBypass(player)) {
            if (config.getTarget().isStrictMaxHardCap() && state.onlinePlayers() >= config.getTarget().getMaxPlayersHard()) {
                return AdmissionDecision.deny("FULL_HARD");
            }
            return AdmissionDecision.allow("BYPASS");
        }
        if (payloadJson != null && !payloadJson.isBlank()) {
            TargetAdmission.AdmissionResult result = admission.evaluatePayload(payloadJson, nowMs);
            if (result.allowed()) {
                return AdmissionDecision.allow(result.reason());
            }
            return AdmissionDecision.deny(result.reason());
        }
        TargetCapacity capacity = currentCapacity(nowMs);
        if (capacity.canPublicJoin()) {
            return AdmissionDecision.allow("PUBLIC");
        }
        if (config.getTarget().isRedirectDirectToHub()) {
            return AdmissionDecision.redirect("FULL_PUBLIC");
        }
        return AdmissionDecision.deny("FULL_PUBLIC");
    }

    private boolean hasBypass(TargetPlayer player) {
        List<String> bypassPermissions = config.getPermissions().getBypassPermissions();
        for (String permission : bypassPermissions) {
            if (player.hasPermission(permission)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int onlinePlayers() {
        return state.onlinePlayers();
    }

    @Override
    public TargetCapacity currentCapacity(long nowMs) {
        int online = state.onlinePlayers();
        int activeReservations = reservationManager.activeCount(nowMs);
        return new TargetCapacity(online, config.getTarget().getMaxPlayersHard(), config.getTarget().getReservedSlots(), activeReservations);
    }

    public ReservationManager getReservationManager() {
        return reservationManager;
    }

    public int nonceCacheSize() {
        return nonceCache.size();
    }

    public record AdmissionDecision(Decision decision, String reason) {
        public static AdmissionDecision allow(String reason) {
            return new AdmissionDecision(Decision.ALLOW, reason);
        }

        public static AdmissionDecision redirect(String reason) {
            return new AdmissionDecision(Decision.REDIRECT, reason);
        }

        public static AdmissionDecision deny(String reason) {
            return new AdmissionDecision(Decision.DENY, reason);
        }

        public boolean isAllowed() {
            return decision == Decision.ALLOW;
        }
    }

    public enum Decision {
        ALLOW,
        REDIRECT,
        DENY
    }

    public interface TargetState {
        int onlinePlayers();
    }

    public interface TargetPlayer {
        UUID uuid();

        boolean hasPermission(String permission);

        void referToServer(String host, int port, String payload);
    }
}
