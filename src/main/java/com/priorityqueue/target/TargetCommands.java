package com.priorityqueue.target;

public class TargetCommands {
    private final TargetController controller;
    private final CommandActions actions;

    public TargetCommands(TargetController controller, CommandActions actions) {
        this.controller = controller;
        this.actions = actions;
    }

    public void handle(AdminCommandContext context, String subcommand, String[] args) {
        switch (subcommand.toLowerCase()) {
            case "reload" -> {
                actions.reload();
                context.reply("PriorityQueue reloaded.");
            }
            case "status" -> {
                int online = controller.onlinePlayers();
                TargetCapacity capacity = controller.currentCapacity(System.currentTimeMillis());
                context.reply("Online=" + online
                        + " maxHard=" + capacity.maxHard()
                        + " publicCap=" + capacity.publicCap()
                        + " reserved=" + capacity.reservedSlots()
                        + " activeReservations=" + capacity.activeReservations()
                        + " nonceCache=" + controller.nonceCacheSize());
            }
            default -> context.reply("Usage: /pq <reload|status>");
        }
    }

    public interface AdminCommandContext {
        void reply(String message);
    }

    public interface CommandActions {
        void reload();
    }
}
