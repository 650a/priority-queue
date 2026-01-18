package com.priorityqueue.hub;

import com.priorityqueue.config.PriorityQueueConfig;
import com.priorityqueue.core.QueueEntry;

import java.util.List;

public class HubCommands {
    private final HubController controller;
    private final PriorityQueueConfig config;
    private final PlayerResolver resolver;
    private final AdminActions adminActions;

    public HubCommands(HubController controller, PriorityQueueConfig config, PlayerResolver resolver, AdminActions adminActions) {
        this.controller = controller;
        this.config = config;
        this.resolver = resolver;
        this.adminActions = adminActions;
    }

    public void handle(PlayerCommandContext context, String subcommand, String[] args) {
        long nowMs = System.currentTimeMillis();
        switch (subcommand.toLowerCase()) {
            case "join" -> controller.joinQueue(context.player(), nowMs);
            case "leave" -> controller.leaveQueue(context.player());
            case "status" -> {
                HubController.QueueStatus status = controller.status(context.player().uuid(), nowMs);
                if (status.position() <= 0) {
                    context.reply("You are not in the queue.");
                } else if (status.etaMs() < 0) {
                    context.reply("Queue position: " + status.position() + "/" + status.total() + " (ETA unavailable)");
                } else {
                    context.reply("Queue position: " + status.position() + "/" + status.total() + " (ETA " + (status.etaMs() / 1000) + "s)");
                }
            }
            case "ranks" -> config.getRanks().forEach(rank ->
                    context.reply(rank.getName() + ": weight=" + rank.getWeight() + " perm=" + rank.getPermission())
            );
            case "reload" -> {
                if (!context.isAdmin()) {
                    context.reply("No permission.");
                    return;
                }
                adminActions.reload();
                context.reply("PriorityQueue reloaded.");
            }
            case "dump" -> {
                if (!context.isAdmin()) {
                    context.reply("No permission.");
                    return;
                }
                List<QueueEntry> entries = controller.snapshot(nowMs);
                entries.stream().limit(20).forEach(entry ->
                        context.reply(entry.getUsername() + " (" + entry.getUuid() + ") weight=" + entry.getBaseWeight())
                );
            }
            case "kick" -> {
                if (!context.isAdmin() || args.length == 0) {
                    context.reply("Usage: /pq kick <user>");
                    return;
                }
                boolean removed = controller.kickByName(args[0]);
                context.reply(removed ? "Removed from queue." : "User not found.");
            }
            case "force" -> {
                if (!context.isAdmin() || args.length == 0) {
                    context.reply("Usage: /pq force <user>");
                    return;
                }
                HubController.HubPlayer player = resolver.findByName(args[0]);
                if (player == null) {
                    context.reply("Player not online.");
                    return;
                }
                boolean ok = controller.forceTransfer(player, nowMs);
                context.reply(ok ? "Transfer attempted." : "Unable to reserve transfer.");
            }
            case "pause" -> {
                if (!context.isAdmin() || args.length == 0) {
                    context.reply("Usage: /pq pause on|off");
                    return;
                }
                boolean pause = args[0].equalsIgnoreCase("on");
                controller.setPaused(pause);
                context.reply(pause ? "Transfers paused." : "Transfers resumed.");
            }
            default -> context.reply("Usage: /pq <join|leave|status|ranks|reload|dump|kick|force|pause>");
        }
    }

    public interface PlayerCommandContext {
        HubController.HubPlayer player();

        void reply(String message);

        boolean isAdmin();
    }

    public interface PlayerResolver {
        HubController.HubPlayer findByName(String username);
    }

    public interface AdminActions {
        void reload();
    }
}
