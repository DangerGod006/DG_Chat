package com.dangergod.dgchat.commands;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class DGCommand implements CommandExecutor, TabCompleter {

    private final DGChat plugin;

    // Whitelist undo stack: stores previous whitelist state
    private Set<String> whitelistUndoSnapshot = null;

    public DGCommand(DGChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "help":
                sendHelp(sender);
                break;

            case "reload":
                handleReload(sender);
                break;

            case "version":
            case "ver":
            case "info":
                handleVersion(sender);
                break;

            case "status":
                handleStatus(sender);
                break;

            case "chat":
                handleChat(sender, args);
                break;

            case "clear":
            case "clearchat":
                handleClearChat(sender);
                break;

            case "slowmode":
            case "slow":
                handleSlowMode(sender, args);
                break;

            case "msgtoggle":
            case "togglemsg":
                handleMsgToggle(sender);
                break;

            case "resetwarnings":
            case "resetwarn":
                handleResetWarnings(sender, args);
                break;

            case "warn":
                handleWarn(sender, args);
                break;

            case "unwarn":
                handleUnwarn(sender, args);
                break;

            case "tournament":
                handleTournament(sender, args);
                break;

            case "pingspoof":
                handlePingSpoof(sender, args);
                break;

            case "bossbar":
                handleBossBar(sender, args);
                break;

            case "belowname":
                handleBelowName(sender, args);
                break;

            case "animation":
                handleAnimation(sender);
                break;

            case "whitelist":
                handleWhitelist(sender, args);
                break;

            case "restart":
            case "restartserver":
                handleRestart(sender, args);
                break;

            default:
                sender.sendMessage(plugin.parseMessage(
                        "<color:#FF4444>❌ ᴜɴᴋɴᴏᴡɴ ᴄᴏᴍᴍᴀɴᴅ!</color> <gray>ᴜꜱᴇ <yellow>/ᴅɢ ʜᴇʟᴘ</yellow> ꜰᴏʀ ʜᴇʟᴘ.</gray>"));
                break;
        }

        return true;
    }

    // ═══════════════════════════════════════════════════════════
    // RELOAD COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleReload(CommandSender sender) {
        if (!hasPermission(sender, "dgchat.admin.reload")) {
            return;
        }

        long startTime = System.currentTimeMillis();
        plugin.reloadPlugin();
        long endTime = System.currentTimeMillis();

        sender.sendMessage(plugin.parseMessage(
                "<gradient:#58FF00:#29FF06>✔ ᴅɢ_ᴄʜᴀᴛ ʀᴇʟᴏᴀᴅᴇᴅ ꜱᴜᴄᴄᴇꜱꜱꜰᴜʟʟʏ!</gradient> <gray>(" + (endTime - startTime) + "ᴍꜱ)</gray>"));
    }

    // ═══════════════════════════════════════════════════════════
    // VERSION COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleVersion(CommandSender sender) {
        String version = plugin.getDescription().getVersion();
        String author = String.join(", ", plugin.getDescription().getAuthors());

        sender.sendMessage(Component.empty());
        sender.sendMessage(plugin.parseMessage("<gradient:#FFD700:#FFA500><bold>╔══════════════════════════════════╗</bold></gradient>"));
        sender.sendMessage(plugin.parseMessage("<gradient:#FFD700:#FFA500><bold>║</bold></gradient>      <b><gradient:#FF6B35:#FFD700>ᴅɢ_ᴄʜᴀᴛ</gradient></b> <gray>ᴠ" + version + "</gray>"));
        sender.sendMessage(plugin.parseMessage("<gradient:#FFD700:#FFA500><bold>║</bold></gradient>"));
        sender.sendMessage(plugin.parseMessage("<gradient:#FFD700:#FFA500><bold>║</bold></gradient>  <gray>ᴀᴜᴛʜᴏʀ:</gray> <yellow>" + author + "</yellow>"));
        sender.sendMessage(plugin.parseMessage("<gradient:#FFD700:#FFA500><bold>║</bold></gradient>  <gray>ᴡᴇʙꜱɪᴛᴇ:</gray> <gradient:#00BFFF:#1E90FF>ꜱᴛᴏʀᴇ.ᴛᴏᴜʀɴᴀᴍᴇɴᴛᴍᴄ.ꜰᴜɴ</gradient>"));
        sender.sendMessage(plugin.parseMessage("<gradient:#FFD700:#FFA500><bold>║</bold></gradient>"));
        sender.sendMessage(plugin.parseMessage("<gradient:#FFD700:#FFA500><bold>╚══════════════════════════════════╝</bold></gradient>"));
        sender.sendMessage(Component.empty());
    }

    // ═══════════════════════════════════════════════════════════
    // STATUS COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleStatus(CommandSender sender) {
        if (!hasPermission(sender, "dgchat.admin.status")) {
            return;
        }

        boolean chatEnabled = plugin.getChatManager().isGlobalChatEnabled();
        boolean slowMode = plugin.getChatManager().isSlowModeEnabled();
        int slowModeDelay = plugin.getChatManager().getSlowModeDelay();
        int onlinePlayers = Bukkit.getOnlinePlayers().size();

        String chatStatus = chatEnabled ?
                "<gradient:#58FF00:#29FF06>ᴇɴᴀʙʟᴇᴅ</gradient>" :
                "<color:#FF4444>ᴅɪꜱᴀʙʟᴇᴅ</color>";
        String slowStatus = slowMode ?
                "<gradient:#FFD700:#FFA500>" + slowModeDelay + "ꜱ</gradient>" :
                "<gray>ᴏꜰꜰ</gray>";

        sender.sendMessage(Component.empty());
        sender.sendMessage(plugin.parseMessage("<b><gradient:#FFD700:#FFA500>═══════ ᴅɢ_ᴄʜᴀᴛ ꜱᴛᴀᴛᴜꜱ ═══════</gradient></b>"));
        sender.sendMessage(Component.empty());
        sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>ɢʟᴏʙᴀʟ ᴄʜᴀᴛ:</white> " + chatStatus));
        sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>ꜱʟᴏᴡ ᴍᴏᴅᴇ:</white> " + slowStatus));
        sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>ᴏɴʟɪɴᴇ ᴘʟᴀʏᴇʀꜱ:</white> <yellow>" + onlinePlayers + "</yellow>"));
        sender.sendMessage(Component.empty());
        sender.sendMessage(plugin.parseMessage("<b><gradient:#FFD700:#FFA500>══════════════════════════════</gradient></b>"));
        sender.sendMessage(Component.empty());
    }

    // ═══════════════════════════════════════════════════════════
    // CHAT COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleChat(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "dgchat.admin.chat")) {
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴜꜱᴀɢᴇ:</color> <yellow>/ᴅɢ ᴄʜᴀᴛ <ᴏɴ|ᴏꜰꜰ></yellow>"));
            return;
        }

        switch (args[1].toLowerCase()) {
            case "on":
            case "enable":
            case "true":
                plugin.getChatManager().setGlobalChatEnabled(true);
                break;

            case "off":
            case "disable":
            case "false":
                plugin.getChatManager().setGlobalChatEnabled(false);
                break;

            case "toggle":
                boolean current = plugin.getChatManager().isGlobalChatEnabled();
                plugin.getChatManager().setGlobalChatEnabled(!current);
                break;

            default:
                sender.sendMessage(plugin.parseMessage(
                        "<color:#FF4444>❌ ᴜꜱᴀɢᴇ:</color> <yellow>/ᴅɢ ᴄʜᴀᴛ <ᴏɴ|ᴏꜰꜰ|ᴛᴏɢɢʟᴇ></yellow>"));
                break;
        }
    }

    // ═══════════════════════════════════════════════════════════
    // CLEAR CHAT COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleClearChat(CommandSender sender) {
        if (!hasPermission(sender, "dgchat.admin")) {
            return;
        }

        if (sender instanceof Player) {
            plugin.getChatManager().clearChat((Player) sender);
        } else {
            // Console: send 100 blank lines to non-bypass players, then broadcast
            String message = plugin.getConfig().getString(
                    "chat-management.global-chat-messages.cleared",
                    "<gradient:#F7971E:#FFD200><bold>⚠ Chat Cleared</bold></gradient> <gray>— By Console</gray>");
            Component notify = plugin.parseMessage(message.replace("%player%", "Console"));
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.hasPermission("dgchat.bypass.clearchat")) {
                    for (int i = 0; i < 100; i++) {
                        player.sendMessage("");
                    }
                }
                player.sendMessage(notify);
            }
            sender.sendMessage(plugin.parseMessage("<gradient:#58FF00:#29FF06>✔ ᴄʜᴀᴛ ᴄʟᴇᴀʀᴇᴅ!</gradient>"));
        }
    }

    // ═══════════════════════════════════════════════════════════
    // SLOW MODE COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleSlowMode(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "dgchat.admin.slowmode")) {
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴜꜱᴀɢᴇ:</color> <yellow>/ᴅɢ ꜱʟᴏᴡᴍᴏᴅᴇ <ᴏꜰꜰ|ꜱᴇᴄᴏɴᴅꜱ></yellow>"));
            return;
        }

        String arg = args[1].toLowerCase();

        if (arg.equals("off") || arg.equals("disable") || arg.equals("0")) {
            plugin.getChatManager().setSlowMode(false, 0);
            return;
        }

        try {
            int seconds = Integer.parseInt(arg);
            if (seconds < 1 || seconds > 300) {
                sender.sendMessage(plugin.parseMessage(
                        "<color:#FF4444>❌ ɪɴᴠᴀʟɪᴅ ᴅᴇʟᴀʏ!</color> <gray>ᴍᴜꜱᴛ ʙᴇ ʙᴇᴛᴡᴇᴇɴ 1-300 ꜱᴇᴄᴏɴᴅꜱ.</gray>"));
                return;
            }
            plugin.getChatManager().setSlowMode(true, seconds);
        } catch (NumberFormatException e) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ɪɴᴠᴀʟɪᴅ ɴᴜᴍʙᴇʀ!</color> <gray>ᴘʟᴇᴀꜱᴇ ᴇɴᴛᴇʀ ᴀ ᴠᴀʟɪᴅ ɴᴜᴍʙᴇʀ.</gray>"));
        }
    }

    // ═══════════════════════════════════════════════════════════
    // MSG TOGGLE COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleMsgToggle(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴏɴʟʏ ᴘʟᴀʏᴇʀꜱ ᴄᴀɴ ᴜꜱᴇ ᴛʜɪꜱ ᴄᴏᴍᴍᴀɴᴅ!</color>"));
            return;
        }

        plugin.getMessageManager().toggleMessages((Player) sender);
    }

    // ═══════════════════════════════════════════════════════════
    // ANIMATION COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleAnimation(CommandSender sender) {
        if (!hasPermission(sender, "dgchat.admin")) {
            return;
        }
        var animations = plugin.getAnimationManager().getAnimations();
        if (animations.isEmpty()) {
            sender.sendMessage(plugin.parseMessage("<gray>No animations loaded.</gray>"));
            return;
        }
        sender.sendMessage(plugin.parseMessage("<b><gradient:#FFD700:#FFA500>═══ Loaded Animations ═══</gradient></b>"));
        for (var entry : animations.entrySet()) {
            sender.sendMessage(plugin.parseMessage(
                    "  <yellow>%animation:" + entry.getKey() + "%</yellow>"
                            + " <gray>— " + entry.getValue().getFrameCount() + " frames"
                            + " @ " + entry.getValue().intervalMs + "ms"
                            + " (" + entry.getValue().getTotalDurationMs() + "ms total)</gray>"));
        }
        sender.sendMessage(plugin.parseMessage("<b><gradient:#FFD700:#FFA500>════════════════════════</gradient></b>"));
    }

    // ═══════════════════════════════════════════════════════════
    // BOSSBAR COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleBossBar(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "dgchat.admin")) {
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ Usage:</color> <yellow>/dg bossbar <toggle|reload></yellow>"));
            return;
        }
        switch (args[1].toLowerCase()) {
            case "toggle":
                if (!(sender instanceof Player)) {
                    sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ Players only!</color>"));
                    return;
                }
                plugin.getBossBarManager().toggle((Player) sender);
                break;
            case "reload":
                plugin.getBossBarManager().reload();
                sender.sendMessage(plugin.parseMessage("<gradient:#58FF00:#29FF06>✔ BossBar reloaded!</gradient>"));
                break;
            default:
                sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ Usage:</color> <yellow>/dg bossbar <toggle|reload></yellow>"));
        }
    }

    // ═══════════════════════════════════════════════════════════
    // BELOWNAME COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleBelowName(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "dgchat.admin")) {
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ Usage:</color> <yellow>/dg belowname <on|off|reload></yellow>"));
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on": case "enable":
                plugin.getConfig().set("belowname.enabled", true);
                plugin.saveConfig();
                plugin.getBelowNameManager().reload();
                sender.sendMessage(plugin.parseMessage("<gradient:#58FF00:#29FF06>✔ BelowName enabled!</gradient>"));
                break;
            case "off": case "disable":
                plugin.getConfig().set("belowname.enabled", false);
                plugin.saveConfig();
                plugin.getBelowNameManager().unload();
                sender.sendMessage(plugin.parseMessage("<gradient:#ED213A:#93291E>✖ BelowName disabled!</gradient>"));
                break;
            case "reload":
                plugin.getBelowNameManager().reload();
                sender.sendMessage(plugin.parseMessage("<gradient:#58FF00:#29FF06>✔ BelowName reloaded!</gradient>"));
                break;
            default:
                sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ Usage:</color> <yellow>/dg belowname <on|off|reload></yellow>"));
        }
    }

    // ═══════════════════════════════════════════════════════════
    // PING SPOOF COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handlePingSpoof(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "dgchat.admin")) {
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ Usage:</color> <yellow>/dg pingspoof <on|off|<value>></yellow>"));
            return;
        }

        switch (args[1].toLowerCase()) {
            case "on": case "enable":
                plugin.getPingSpoofManager().setEnabled(true);
                sender.sendMessage(plugin.parseMessage(
                        "<gradient:#58FF00:#29FF06>✔ Ping Spoof enabled!</gradient> <gray>Fake ping: <yellow>"
                                + plugin.getPingSpoofManager().getValue() + "ms</yellow></gray>"));
                break;
            case "off": case "disable":
                plugin.getPingSpoofManager().setEnabled(false);
                sender.sendMessage(plugin.parseMessage(
                        "<gradient:#ED213A:#93291E>✖ Ping Spoof disabled!</gradient> <gray>Real pings restored.</gray>"));
                break;
            default:
                try {
                    int val = Integer.parseInt(args[1]);
                    if (val < 0 || val > 9999) {
                        sender.sendMessage(plugin.parseMessage(
                                "<color:#FF4444>❌ Value must be between 0 and 9999.</color>"));
                        return;
                    }
                    plugin.getPingSpoofManager().setValue(val);
                    sender.sendMessage(plugin.parseMessage(
                            "<gradient:#58FF00:#29FF06>✔ Ping Spoof value set to <yellow>" + val + "ms</yellow>!</gradient>"));
                } catch (NumberFormatException e) {
                    sender.sendMessage(plugin.parseMessage(
                            "<color:#FF4444>❌ Usage:</color> <yellow>/dg pingspoof <on|off|<value>></yellow>"));
                }
                break;
        }
    }

    // ═══════════════════════════════════════════════════════════
    // TOURNAMENT COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleTournament(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "dgchat.admin")) return;

        if (args.length < 2) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴜꜱᴀɢᴇ:</color> <yellow>/ᴅɢ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ <ᴏɴ|ᴏꜰꜰ></yellow>"));
            return;
        }

        boolean enable;
        switch (args[1].toLowerCase()) {
            case "on":  case "true":  case "enable":  enable = true;  break;
            case "off": case "false": case "disable": enable = false; break;
            default:
                sender.sendMessage(plugin.parseMessage(
                        "<color:#FF4444>❌ ᴜꜱᴀɢᴇ:</color> <yellow>/ᴅɢ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ <ᴏɴ|ᴏꜰꜰ></yellow>"));
                return;
        }

        plugin.getHoverConfig().set("tournament-mode.enabled", enable);
        plugin.getHoverManager().reload();

        if (enable) {
            Bukkit.broadcast(plugin.parseMessage(
                    "<gradient:#FFD700:#FF8C00><bold>🏆 TOURNAMENT MODE ACTIVATED!</bold></gradient> <gray>— Hover stats are now tournament-focused!</gray>"));
        } else {
            Bukkit.broadcast(plugin.parseMessage(
                    "<gradient:#11998E:#38EF7D><bold>✓ Tournament Mode Disabled</bold></gradient> <gray>— Hover stats restored to normal!</gray>"));
        }
    }

    // ═══════════════════════════════════════════════════════════
    // RESTART COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleRestart(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "dgchat.admin.restart")) return;
        // Strip first arg ("restart"/"restartserver") and delegate to RestartCommand logic
        String[] shifted = args.length > 1 ? java.util.Arrays.copyOfRange(args, 1, args.length) : new String[0];
        if (shifted.length == 0) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ Usage:</color> <yellow>/dg restart <time> [reason]</yellow> <gray>— e.g. <white>5m Update</white></gray>"));
            sender.sendMessage(plugin.parseMessage(
                    "  <yellow>/dg restart cancel</yellow> <gray>— cancel active restart</gray>"));
            sender.sendMessage(plugin.parseMessage(
                    "  <yellow>/dg restart status</yellow> <gray>— view restart status</gray>"));
            return;
        }

        if (shifted[0].equalsIgnoreCase("cancel")) {
            if (!plugin.getRestartManager().isActive()) {
                sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ No active restart to cancel!</color>"));
                return;
            }
            plugin.getRestartManager().cancelRestart();
            return;
        }

        if (shifted[0].equalsIgnoreCase("status")) {
            var rm = plugin.getRestartManager();
            sender.sendMessage(Component.empty());
            sender.sendMessage(plugin.parseMessage("<b><gradient:#FFD700:#FFA500>═══ RESTART STATUS ═══</gradient></b>"));
            if (rm.isActive()) {
                sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>Status:</white> <gradient:#FF416C:#FF4B2B>ACTIVE</gradient>"));
                sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>Time left:</white> <yellow>" + com.dangergod.dgchat.managers.RestartManager.formatTime(rm.getRemainingSeconds()) + "</yellow>"));
                sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>Reason:</white> <gray>" + rm.getReason() + "</gray>"));
            } else {
                sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>Status:</white> <gradient:#58FF00:#29FF06>IDLE</gradient>"));
            }
            sender.sendMessage(Component.empty());
            return;
        }

        int seconds = RestartCommand.parseTime(shifted[0]);
        if (seconds <= 0) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ Invalid time!</color> <gray>Use: <yellow>10s</yellow>, <yellow>5m</yellow>, <yellow>1h</yellow>, <yellow>1h30m</yellow></gray>"));
            return;
        }

        StringBuilder rb = new StringBuilder();
        for (int i = 1; i < shifted.length; i++) rb.append(shifted[i]).append(" ");
        String reason = rb.toString().trim();
        if (reason.isEmpty()) reason = "Scheduled Maintenance";

        plugin.getRestartManager().startRestart(seconds, reason, sender.getName());
    }

    // ═══════════════════════════════════════════════════════════
    // WHITELIST COMMANDS
    // ═══════════════════════════════════════════════════════════

    private void handleWhitelist(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "dgchat.whitelist")) {
            return;
        }

        // /dg whitelist list
        if (args.length == 2 && args[1].equalsIgnoreCase("list")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(plugin.parseMessage(
                        "<color:#FF4444>❌ ᴏɴʟʏ ᴘʟᴀʏᴇʀꜱ ᴄᴀɴ ᴏᴘᴇɴ ᴛʜᴇ ɢᴜɪ!</color>"));
                return;
            }
            plugin.getWhitelistGUI().open((Player) sender, 0);
            return;
        }

        // /dg whitelist all
        if (args.length == 2 && args[1].equalsIgnoreCase("all")) {
            // Save snapshot for undo
            whitelistUndoSnapshot = new HashSet<>(Bukkit.getWhitelistedPlayers()
                    .stream().map(p -> p.getName()).collect(Collectors.toSet()));

            int count = 0;
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.isWhitelisted()) {
                    player.setWhitelisted(true);
                    count++;
                }
            }

            final int added = count;
            sender.sendMessage(plugin.parseMessage(
                    "<gradient:#58FF00:#29FF06>✔ ᴡʜɪᴛᴇʟɪꜱᴛᴇᴅ <yellow>" + added + "</yellow> ᴏɴʟɪɴᴇ ᴘʟᴀʏᴇʀ(ꜱ)!</gradient>"));
            return;
        }

        // /dg whitelist remove all
        if (args.length == 3 && args[1].equalsIgnoreCase("remove") && args[2].equalsIgnoreCase("all")) {
            // Save snapshot for undo
            whitelistUndoSnapshot = new HashSet<>(Bukkit.getWhitelistedPlayers()
                    .stream().map(p -> p.getName()).collect(Collectors.toSet()));

            int count = 0;
            for (org.bukkit.OfflinePlayer player : Bukkit.getWhitelistedPlayers()) {
                player.setWhitelisted(false);
                count++;
            }

            final int removed = count;
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>✔ ʀᴇᴍᴏᴠᴇᴅ <yellow>" + removed + "</yellow> ᴘʟᴀʏᴇʀ(ꜱ) ꜰʀᴏᴍ ᴡʜɪᴛᴇʟɪꜱᴛ!</color>"));
            return;
        }

        // /dg whitelist undo
        if (args.length == 2 && args[1].equalsIgnoreCase("undo")) {
            if (whitelistUndoSnapshot == null) {
                sender.sendMessage(plugin.parseMessage(
                        "<color:#FF4444>❌ ɴᴏᴛʜɪɴɢ ᴛᴏ ᴜɴᴅᴏ!</color> <gray>ɴᴏ ᴘʀᴇᴠɪᴏᴜꜱ ᴡʜɪᴛᴇʟɪꜱᴛ ᴀᴄᴛɪᴏɴ ꜰᴏᴜɴᴅ.</gray>"));
                return;
            }

            // Remove all current whitelisted players
            for (org.bukkit.OfflinePlayer player : Bukkit.getWhitelistedPlayers()) {
                player.setWhitelisted(false);
            }

            // Restore snapshot
            for (String name : whitelistUndoSnapshot) {
                org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayer(name);
                op.setWhitelisted(true);
            }

            int restored = whitelistUndoSnapshot.size();
            whitelistUndoSnapshot = null;

            sender.sendMessage(plugin.parseMessage(
                    "<gradient:#FFD700:#FFA500>↩ ᴡʜɪᴛᴇʟɪꜱᴛ ʀᴇꜱᴛᴏʀᴇᴅ ᴛᴏ ᴘʀᴇᴠɪᴏᴜꜱ ꜱᴛᴀᴛᴇ!</gradient> <gray>(" + restored + " ᴘʟᴀʏᴇʀꜱ)</gray>"));
            return;
        }

        // Usage
        sender.sendMessage(plugin.parseMessage("<b><gradient:#DA70D6:#9B59B6>ᴡʜɪᴛᴇʟɪꜱᴛ ᴄᴏᴍᴍᴀɴᴅꜱ:</gradient></b>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴡʜɪᴛᴇʟɪꜱᴛ ʟɪꜱᴛ</yellow> <gray>— ᴏᴘᴇɴ ᴡʜɪᴛᴇʟɪꜱᴛ ɢᴜɪ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴡʜɪᴛᴇʟɪꜱᴛ ᴀʟʟ</yellow> <gray>— ᴡʜɪᴛᴇʟɪꜱᴛ ᴀʟʟ ᴏɴʟɪɴᴇ ᴘʟᴀʏᴇʀꜱ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴡʜɪᴛᴇʟɪꜱᴛ ʀᴇᴍᴏᴠᴇ ᴀʟʟ</yellow> <gray>— ʀᴇᴍᴏᴠᴇ ᴀʟʟ ꜰʀᴏᴍ ᴡʜɪᴛᴇʟɪꜱᴛ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴡʜɪᴛᴇʟɪꜱᴛ ᴜɴᴅᴏ</yellow> <gray>— ᴜɴᴅᴏ ʟᴀꜱᴛ ᴡʜɪᴛᴇʟɪꜱᴛ ᴀᴄᴛɪᴏɴ</gray>"));
    }

    // ═══════════════════════════════════════════════════════════
    // WARN COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleWarn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dgchat.warn")) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ No permission!</color>"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ Usage: /dg warn <player> [reason]</color>"));
            return;
        }
        String[] shifted = java.util.Arrays.copyOfRange(args, 1, args.length);
        plugin.getWarnCommand().onCommand(sender, null, "warn", shifted);
    }

    private void handleUnwarn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dgchat.warn")) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ No permission!</color>"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>❌ Usage: /dg unwarn <player></color>"));
            return;
        }
        String[] shifted = java.util.Arrays.copyOfRange(args, 1, args.length);
        plugin.getWarnCommand().onCommand(sender, null, "unwarn", shifted);
    }

    // ═══════════════════════════════════════════════════════════
    // RESET WARNINGS COMMAND
    // ═══════════════════════════════════════════════════════════

    private void handleResetWarnings(CommandSender sender, String[] args) {
        if (!hasPermission(sender, "dgchat.admin.resetwarnings")) {
            return;
        }

        if (args.length < 2) {
            plugin.getChatManager().resetAllWarnings();
            sender.sendMessage(plugin.parseMessage(
                    "<gradient:#58FF00:#29FF06>✔ All player warnings have been reset!</gradient>"));
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ Player not found!</color>"));
            return;
        }

        plugin.getChatManager().resetWarnings(target);
        sender.sendMessage(plugin.parseMessage(
                "<gradient:#58FF00:#29FF06>✔ Warnings reset for</gradient> <yellow>" + target.getName() + "</yellow>"));
    }

    // ═══════════════════════════════════════════════════════════
    // HELP MENU
    // ═══════════════════════════════════════════════════════════

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.empty());
        sender.sendMessage(plugin.parseMessage("<b><gradient:#FFD700:#FFA500>═══════ ᴅɢ_ᴄʜᴀᴛ ᴄᴏᴍᴍᴀɴᴅꜱ ═══════</gradient></b>"));
        sender.sendMessage(Component.empty());

        // General commands
        sender.sendMessage(plugin.parseMessage("<b><gradient:#FF6B35:#FFD700>ɢᴇɴᴇʀᴀʟ:</gradient></b>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ʜᴇʟᴘ</yellow> <gray>— ꜱʜᴏᴡ ᴛʜɪꜱ ʜᴇʟᴘ ᴍᴇɴᴜ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴠᴇʀꜱɪᴏɴ</yellow> <gray>— ꜱʜᴏᴡ ᴘʟᴜɢɪɴ ɪɴꜰᴏ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴍꜱɢᴛᴏɢɢʟᴇ</yellow> <gray>— ᴛᴏɢɢʟᴇ ᴘʀɪᴠᴀᴛᴇ ᴍᴇꜱꜱᴀɢᴇꜱ</gray>"));

        // Admin commands
        if (sender.hasPermission("dgchat.admin")) {
            sender.sendMessage(Component.empty());
            sender.sendMessage(plugin.parseMessage("<b><color:#FF4444>ᴀᴅᴍɪɴ:</color></b>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ʀᴇʟᴏᴀᴅ</yellow> <gray>— ʀᴇʟᴏᴀᴅ ᴄᴏɴꜰɪɢᴜʀᴀᴛɪᴏɴ</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ꜱᴛᴀᴛᴜꜱ</yellow> <gray>— ꜱʜᴏᴡ ᴘʟᴜɢɪɴ ꜱᴛᴀᴛᴜꜱ</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴄʜᴀᴛ <ᴏɴ|ᴏꜰꜰ></yellow> <gray>— ᴛᴏɢɢʟᴇ ɢʟᴏʙᴀʟ ᴄʜᴀᴛ</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴄʟᴇᴀʀ</yellow> <gray>— ᴄʟᴇᴀʀ ᴄʜᴀᴛ</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ꜱʟᴏᴡᴍᴏᴅᴇ <ᴏꜰꜰ|ꜱᴇᴄ></yellow> <gray>— ꜱᴇᴛ ꜱʟᴏᴡ ᴍᴏᴅᴇ</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ <ᴏɴ|ᴏꜰꜰ></yellow> <gray>— ᴛᴏɢɢʟᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ʜᴏᴠᴇʀ</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/dg restart <time> [reason]</yellow> <gray>— e.g. /dg restart 5m Update</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/dg restart cancel</yellow> <gray>— cancel restart</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/dg restart status</yellow> <gray>— restart status</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/dg pingspoof <on|off|value></yellow> <gray>— fake ping for all players</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/dg bossbar <toggle|reload></yellow> <gray>— manage boss bars</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/dg belowname <on|off|reload></yellow> <gray>— toggle below-name objective</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/dg animation</yellow> <gray>— list all loaded animations</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ʀᴇꜱᴇᴛᴡᴀʀɴ [ᴘʟᴀʏᴇʀ]</yellow> <gray>— ʀᴇꜱᴇᴛ ᴡᴀʀɴɪɴɢꜱ</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴡᴀʀɴ <ᴘʟᴀʏᴇʀ> [ʀᴇᴀꜱᴏɴ]</yellow> <gray>— ᴡᴀʀɴ ᴀ ᴘʟᴀʏᴇʀ</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴜɴᴡᴀʀɴ <ᴘʟᴀʏᴇʀ></yellow> <gray>— ʀᴇᴍᴏᴠᴇ ᴀ ᴡᴀʀɴɪɴɢ</gray>"));
        }

        // Whitelist commands
        if (sender.hasPermission("dgchat.whitelist")) {
            sender.sendMessage(Component.empty());
            sender.sendMessage(plugin.parseMessage("<b><gradient:#DA70D6:#9B59B6>ᴡʜɪᴛᴇʟɪꜱᴛ:</gradient></b>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴡʜɪᴛᴇʟɪꜱᴛ ʟɪꜱᴛ</yellow> <gray>— ᴏᴘᴇɴ ᴡʜɪᴛᴇʟɪꜱᴛ ɢᴜɪ</gray>"));
            sender.sendMessage(plugin.parseMessage("  <yellow>/ᴅɢ ᴡʜɪᴛᴇʟɪꜱᴛ ᴀʟʟ</yellow> <gray>— ᴡʜɪᴛᴇʟɪꜱᴛ ᴀʟʟ ᴏɴʟɪɴᴇ</gray>"));
        }

        sender.sendMessage(Component.empty());
        sender.sendMessage(plugin.parseMessage("<b><gradient:#FFD700:#FFA500>══════════════════════════════</gradient></b>"));
        sender.sendMessage(Component.empty());
    }

    // ═══════════════════════════════════════════════════════════
    // UTILITY METHODS
    // ═══════════════════════════════════════════════════════════

    private boolean hasPermission(CommandSender sender, String permission) {
        if (!sender.hasPermission(permission)) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ɴᴏ ᴘᴇʀᴍɪꜱꜱɪᴏɴ!</color> <gray>ʏᴏᴜ ɴᴇᴇᴅ <red>" + permission + "</red></gray>"));
            return false;
        }
        return true;
    }

    // ═══════════════════════════════════════════════════════════
    // TAB COMPLETER
    // ═══════════════════════════════════════════════════════════

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            List<String> subcommands = new ArrayList<>();

            // Always available
            subcommands.add("help");
            subcommands.add("version");
            subcommands.add("msgtoggle");

            // Admin commands
            if (sender.hasPermission("dgchat.admin")) {
                subcommands.addAll(Arrays.asList("reload", "status", "chat", "clear", "slowmode", "tournament", "pingspoof", "bossbar", "belowname", "animation", "resetwarn", "warn", "unwarn", "restart"));
            }

            if (sender.hasPermission("dgchat.whitelist")) {
                subcommands.add("whitelist");
            }

            return filterCompletions(subcommands, args[0]);
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("whitelist") && args[1].equalsIgnoreCase("remove")) {
            return filterCompletions(Arrays.asList("all"), args[2]);
        }

        if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "chat":
                    if (sender.hasPermission("dgchat.admin.chat")) {
                        return filterCompletions(Arrays.asList("on", "off", "toggle"), args[1]);
                    }
                    break;

                case "tournament":
                    if (sender.hasPermission("dgchat.admin")) {
                        return filterCompletions(Arrays.asList("on", "off"), args[1]);
                    }
                    break;

                case "bossbar":
                    if (sender.hasPermission("dgchat.admin")) {
                        return filterCompletions(Arrays.asList("toggle", "reload"), args[1]);
                    }
                    break;

                case "belowname":
                    if (sender.hasPermission("dgchat.admin")) {
                        return filterCompletions(Arrays.asList("on", "off", "reload"), args[1]);
                    }
                    break;

                case "pingspoof":
                    if (sender.hasPermission("dgchat.admin")) {
                        return filterCompletions(Arrays.asList("on", "off", "1", "0", "100", "200"), args[1]);
                    }
                    break;

                case "restart":
                case "restartserver":
                    if (sender.hasPermission("dgchat.admin.restart")) {
                        return filterCompletions(Arrays.asList("cancel", "status", "30s", "1m", "5m", "10m", "30m", "1h"), args[1]);
                    }
                    break;

                case "slowmode":
                case "slow":
                    if (sender.hasPermission("dgchat.admin.slowmode")) {
                        return filterCompletions(Arrays.asList("off", "3", "5", "10", "30", "60"), args[1]);
                    }
                    break;

                case "resetwarn":
                case "resetwarnings":
                case "warn":
                case "unwarn":
                    return filterPlayers(args[1]);

                case "whitelist":
                    if (sender.hasPermission("dgchat.whitelist")) {
                        return filterCompletions(Arrays.asList("list", "all", "remove", "undo"), args[1]);
                    }
                    break;
            }
        }

        return completions;
    }

    private List<String> filterCompletions(List<String> options, String input) {
        return options.stream()
                .filter(s -> s.toLowerCase().startsWith(input.toLowerCase()))
                .collect(Collectors.toList());
    }

    private List<String> filterPlayers(String input) {
        return Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(input.toLowerCase()))
                .collect(Collectors.toList());
    }
}