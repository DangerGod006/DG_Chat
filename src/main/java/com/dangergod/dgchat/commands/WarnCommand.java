package com.dangergod.dgchat.commands;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.BanList;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

public class WarnCommand implements CommandExecutor, TabCompleter {

    private final DGChat plugin;

    public WarnCommand(DGChat plugin) {
        this.plugin = plugin;
    }

    private int getMaxWarnings() {
        return plugin.getConfig().getInt("warn.max-warnings", 3);
    }

    private long getBanDurationMs() {
        String raw = plugin.getConfig().getString("warn.ban-duration", "2d").trim();
        if (raw.isEmpty()) {
            return 2L * 24 * 60 * 60 * 1000;
        }
        char unit = raw.charAt(raw.length() - 1);
        try {
            long value = Long.parseLong(raw.substring(0, raw.length() - 1));
            switch (Character.toLowerCase(unit)) {
                case 's': return value * 1000L;
                case 'm': return value * 60 * 1000L;
                case 'h': return value * 60 * 60 * 1000L;
                case 'd': return value * 24 * 60 * 60 * 1000L;
                default:  return Long.parseLong(raw) * 1000L; // plain seconds
            }
        } catch (NumberFormatException e) {
            return 2L * 24 * 60 * 60 * 1000; // fallback 2 days
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        // When called from DGCommand, label may be "warn" or "unwarn" explicitly
        String cmd = label != null ? label.toLowerCase() : "warn";

        if (cmd.equals("unwarn")) {
            return handleUnwarn(sender, args);
        }

        if (!plugin.getConfig().getBoolean("warn.enabled", true)) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ The warn system is currently disabled!</color>"));
            return true;
        }

        if (!sender.hasPermission("dgchat.warn")) {
            sender.sendMessage(plugin.parseMessage(msg("warn.no-permission")));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ Usage: /warn <player> [reason]</color>"));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage(plugin.parseMessage(
                    msg("warn.not-online").replace("%player%", args[0])));
            return true;
        }
        if (target.hasPermission("dgchat.bypass.warn")) {
            sender.sendMessage(plugin.parseMessage(msg("warn.cannot-warn")));
            return true;
        }

        String reason = args.length > 1
                ? String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length))
                : "Inappropriate behaviour";

        issueWarn(sender, target, reason);
        return true;
    }

    private boolean handleUnwarn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dgchat.warn")) {
            sender.sendMessage(plugin.parseMessage(msg("warn.no-permission")));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ Usage: /unwarn <player></color>"));
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage(plugin.parseMessage(
                    msg("warn.not-online").replace("%player%", args[0])));
            return true;
        }
        int before = plugin.getChatManager().getWarnCount(target);
        if (before == 0) {
            sender.sendMessage(plugin.parseMessage(
                    msg("warn.no-warnings").replace("%player%", target.getName())));
            return true;
        }
        plugin.getChatManager().removeWarning(target);
        int after = plugin.getChatManager().getWarnCount(target);
        int max = getMaxWarnings();

        sender.sendMessage(plugin.parseMessage(
                msg("warn.unwarn-issuer")
                        .replace("%player%", target.getName())
                        .replace("%warnings%", String.valueOf(after))
                        .replace("%max%", String.valueOf(max))));

        target.sendMessage(plugin.parseMessage(
                msg("warn.unwarn-target")
                        .replace("%issuer%", sender.getName())
                        .replace("%warnings%", String.valueOf(after))
                        .replace("%max%", String.valueOf(max))));
        return true;
    }

    public void issueWarn(CommandSender issuer, Player target, String reason) {
        if (!plugin.getConfig().getBoolean("warn.enabled", true)) {
            return;
        }
        int max = getMaxWarnings();
        int warnings = plugin.getChatManager().addWarning(target);
        String issuerName = issuer != null ? issuer.getName() : "Console";
        String maxStr = String.valueOf(max);
        String warnStr = String.valueOf(warnings);
        String remaining = String.valueOf(max - warnings);

        // Global broadcast
        Bukkit.broadcast(plugin.parseMessage(
                msg("warn.global-broadcast")
                        .replace("%player%", target.getName())
                        .replace("%issuer%", issuerName)
                        .replace("%reason%", reason)
                        .replace("%warnings%", warnStr)
                        .replace("%max%", maxStr)));

        // Private detail to target
        target.sendMessage(plugin.parseMessage(""));
        target.sendMessage(plugin.parseMessage(msg("warn.target-header")));
        target.sendMessage(plugin.parseMessage(
                msg("warn.target-reason").replace("%reason%", reason)));
        target.sendMessage(plugin.parseMessage(
                msg("warn.target-count")
                        .replace("%warnings%", warnStr)
                        .replace("%max%", maxStr)));
        if (warnings < max) {
            target.sendMessage(plugin.parseMessage(
                    msg("warn.target-remaining").replace("%remaining%", remaining)));
        }
        target.sendMessage(plugin.parseMessage(""));

        // Confirmation to issuer
        if (issuer instanceof Player) {
            issuer.sendMessage(plugin.parseMessage(
                    msg("warn.issuer-confirm")
                            .replace("%player%", target.getName())
                            .replace("%warnings%", warnStr)
                            .replace("%max%", maxStr)));
        }

        // Auto-ban at max warnings
        if (warnings >= max) {
            plugin.getChatManager().resetWarnings(target);
            Date expiry = new Date(System.currentTimeMillis() + getBanDurationMs());
            String banReason = "⚠ Auto-banned: reached " + max + " warnings. Last reason: " + reason;

            Bukkit.getBanList(BanList.Type.NAME).addBan(
                    target.getName(), banReason, expiry, issuerName);

            Component kickMsg = plugin.parseMessage(
                    "<gradient:#ED213A:#93291E><bold>☠ YOU HAVE BEEN BANNED</bold></gradient>\n"
                            + "<gray>Reason: <white>" + banReason + "</white>\n"
                            + "Expires: <white>" + expiry + "</white></gray>");
            target.kick(kickMsg);

            Bukkit.broadcast(plugin.parseMessage(
                    msg("warn.ban-broadcast")
                            .replace("%player%", target.getName())
                            .replace("%max%", maxStr)));
        }
    }

    // Helper: read from messages.yml with fallback
    private String msg(String path) {
        return plugin.getMessages().getString(path, "<color:#FF4444>Missing message: " + path + "</color>");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            return new ArrayList<>(List.of("Spamming", "Bad language", "Advertising", "Inappropriate behaviour"));
        }
        return new ArrayList<>();
    }
}
