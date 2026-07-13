package com.dangergod.dgchat.commands;

import com.dangergod.dgchat.DGChat;
import com.dangergod.dgchat.managers.RestartManager;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class RestartCommand implements CommandExecutor, TabCompleter {

    private final DGChat plugin;

    public RestartCommand(DGChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("dgchat.admin.restart")) {
            sender.sendMessage(plugin.parseMessage(plugin.getMessages().getString(
                    "no-permission", "<color:#FF4444>❌ No permission!</color>")));
            return true;
        }

        if (args.length == 0) { sendUsage(sender); return true; }

        switch (args[0].toLowerCase()) {

            case "cancel":
                if (!plugin.getRestartManager().isActive()) {
                    sender.sendMessage(plugin.parseMessage(
                            "<color:#FF4444>❌ No active restart to cancel!</color>"));
                    return true;
                }
                plugin.getRestartManager().cancelRestart();
                return true;

            case "status":
                sendStatus(sender);
                return true;

            default:
                // /dg restartserver <time> [reason...]
                int seconds = parseTime(args[0]);
                if (seconds <= 0) {
                    sender.sendMessage(plugin.parseMessage(
                            "<color:#FF4444>❌ Invalid time!</color> <gray>Use: <yellow>10s</yellow>, <yellow>5m</yellow>, <yellow>1h</yellow>, <yellow>1h30m</yellow></gray>"));
                    return true;
                }

                StringBuilder rb = new StringBuilder();
                for (int i = 1; i < args.length; i++) rb.append(args[i]).append(" ");
                String reason = rb.toString().trim();
                if (reason.isEmpty()) reason = "Scheduled Maintenance";

                plugin.getRestartManager().startRestart(seconds, reason, sender.getName());
                return true;
        }
    }

    private void sendStatus(CommandSender sender) {
        RestartManager rm = plugin.getRestartManager();
        sender.sendMessage(Component.empty());
        sender.sendMessage(plugin.parseMessage("<b><gradient:#FFD700:#FFA500>═══ RESTART STATUS ═══</gradient></b>"));
        if (rm.isActive()) {
            sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>Status:</white> <gradient:#FF416C:#FF4B2B>ACTIVE</gradient>"));
            sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>Time left:</white> <yellow>" + RestartManager.formatTime(rm.getRemainingSeconds()) + "</yellow>"));
            sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>Reason:</white> <gray>" + rm.getReason() + "</gray>"));
            sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <yellow>/dg restartserver cancel</yellow> <gray>to cancel</gray>"));
        } else {
            sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>Status:</white> <gradient:#58FF00:#29FF06>IDLE</gradient>"));
        }
        sender.sendMessage(Component.empty());
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(Component.empty());
        sender.sendMessage(plugin.parseMessage("<b><gradient:#FFD700:#FFA500>═══ RESTART COMMAND ═══</gradient></b>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/dg restartserver <time> [reason]</yellow> <gray>— schedule restart</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/dg restartserver cancel</yellow> <gray>— cancel restart</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/dg restartserver status</yellow> <gray>— view restart status</gray>"));
        sender.sendMessage(plugin.parseMessage("  <gray>Time formats: <white>10s, 5m, 1h, 1h30m, 2h30m15s</white></gray>"));
        sender.sendMessage(Component.empty());
    }

    static int parseTime(String input) {
        int totalSeconds = 0;
        Matcher matcher = Pattern.compile("(\\d+)([smhd])").matcher(input.toLowerCase());
        boolean found = false;
        while (matcher.find()) {
            found = true;
            int value = Integer.parseInt(matcher.group(1));
            switch (matcher.group(2)) {
                case "s": totalSeconds += value; break;
                case "m": totalSeconds += value * 60; break;
                case "h": totalSeconds += value * 3600; break;
                case "d": totalSeconds += value * 86400; break;
            }
        }
        if (!found) {
            try { return Integer.parseInt(input); }
            catch (NumberFormatException e) { return -1; }
        }
        return totalSeconds;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> opts = Arrays.asList("cancel", "status", "30s", "1m", "5m", "10m", "30m", "1h");
            return opts.stream().filter(s -> s.startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        if (args.length == 2 && !args[0].equalsIgnoreCase("cancel") && !args[0].equalsIgnoreCase("status")) {
            return Arrays.asList("Maintenance", "Update", "Bug fix", "Scheduled restart");
        }
        return List.of();
    }
}
