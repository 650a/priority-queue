package com.priorityqueue.hub;

import com.priorityqueue.config.PriorityQueueConfig;

public class HubCommands {
    private final HubController controller;
    private final PriorityQueueConfig config;
    private final AdminActions adminActions;

    public HubCommands(HubController controller, PriorityQueueConfig config, AdminActions adminActions) {
        this.controller = controller;
        this.config = config;
        this.adminActions = adminActions;
    }

    public void handleAnarchy(PlayerCommandContext context) {
        long nowMs = System.currentTimeMillis();
        if (controller.isQueued(context.player().uuid())) {
            HubController.QueueStatus status = controller.status(context.player().uuid(), nowMs);
            context.reply(config.getMessages().getQueued()
                    .replace("{pos}", String.valueOf(status.position()))
                    .replace("{size}", String.valueOf(status.total())));
            return;
        }
        controller.joinQueue(context.player(), nowMs);
    }

    public void handleQueue(PlayerCommandContext context, String subcommand) {
        long nowMs = System.currentTimeMillis();
        switch (subcommand.toLowerCase()) {
            case "leave" -> controller.leaveQueue(context.player());
            case "status" -> {
                HubController.QueueStatus status = controller.status(context.player().uuid(), nowMs);
                context.reply("Queue position: " + status.position() + "/" + status.total());
            }
            case "reload" -> {
                if (!context.isAdmin()) {
                    context.reply("No permission.");
                    return;
                }
                adminActions.reload();
                context.reply("PriorityQueue reloaded.");
            }
            default -> context.reply("Usage: /queue <leave|status|reload>");
        }
    }

    public interface PlayerCommandContext {
        HubController.HubPlayer player();

        void reply(String message);

        boolean isAdmin();
    }

    public interface AdminActions {
        void reload();
    }
}
