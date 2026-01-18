package com.priorityqueue.target;

import com.priorityqueue.config.PriorityQueueConfig;
import com.priorityqueue.crypto.TokenSigner;

import java.util.UUID;

public class GateController {
    private final PriorityQueueConfig config;
    private final TokenSigner tokenSigner;
    private final GateState state;

    public GateController(PriorityQueueConfig config, TokenSigner tokenSigner, GateState state) {
        this.config = config;
        this.tokenSigner = tokenSigner;
        this.state = state;
    }

    public GateDecision handleHandshake(GatePlayer player, String payloadJson, long nowSec) {
        if (payloadJson != null && !payloadJson.isBlank()) {
            TokenSigner.VerificationResult result = tokenSigner.verify(payloadJson, player.uuid().toString(), nowSec);
            if (result.ok()) {
                return GateDecision.allow("TOKEN_OK");
            }
            return GateDecision.redirect("TOKEN_INVALID");
        }

        if (!config.isAllowDirectConnect()) {
            return GateDecision.redirect("HUB_ONLY");
        }

        int online = state.onlinePlayers();
        if (online >= config.getHardCap() || online >= config.getSoftCap()) {
            return GateDecision.redirect("FULL");
        }

        return GateDecision.allow("DIRECT_OK");
    }

    public GateDecision redirectToHub(GatePlayer player, String reason) {
        player.referToServer(config.getHubHost(), config.getHubPort(), reason);
        return GateDecision.redirect(reason);
    }

    public record GateDecision(Decision decision, String reason) {
        public static GateDecision allow(String reason) {
            return new GateDecision(Decision.ALLOW, reason);
        }

        public static GateDecision redirect(String reason) {
            return new GateDecision(Decision.REDIRECT, reason);
        }
    }

    public enum Decision {
        ALLOW,
        REDIRECT
    }

    public interface GateState {
        int onlinePlayers();
    }

    public interface GatePlayer {
        UUID uuid();

        void referToServer(String host, int port, String payload);
    }
}
