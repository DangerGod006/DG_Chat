// ═══════════════════════════════════════════════════════════
// MuteCommand.java
// ═══════════════════════════════════════════════════════════

package com.dangergod.dgchat.commands;

import com.dangergod.dgchat.DGChat;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class MuteCommand implements CommandExecutor, TabCompleter {

    private final DGChat plugin;

    public MuteCommand(DGChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("dgchat.admin.mute")) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ɴᴏ ᴘᴇʀᴍɪꜱꜱɪᴏɴ!</color> <gray>ʏᴏᴜ ɴᴇᴇᴅ <red>dgchat.admin.mute</red></gray>"));
            return true;
        }

        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        String targetName = args[0];
        Player target = Bukkit.getPlayerExact(targetName);

        if (target == null) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴘʟᴀʏᴇʀ ɴᴏᴛ ꜰᴏᴜɴᴅ!</color>"));
            return true;
        }

        // Check if trying to mute self
        if (sender instanceof Player && target.equals(sender)) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ʏᴏᴜ ᴄᴀɴɴᴏᴛ ᴍᴜᴛᴇ ʏᴏᴜʀꜱᴇʟꜰ!</color>"));
            return true;
        }

        // Check if target has bypass permission
        if (target.hasPermission("dgchat.bypass.mute")) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴄᴀɴɴᴏᴛ ᴍᴜᴛᴇ ᴛʜɪꜱ ᴘʟᴀʏᴇʀ!</color>"));
            return true;
        }

        // Parse duration (optional)
        long duration = -1; // -1 = permanent
        String durationStr = "ᴘᴇʀᴍᴀɴᴇɴᴛ";

        if (args.length >= 2) {
            duration = parseDuration(args[1]);
            if (duration > 0) {
                durationStr = formatDuration(duration);
            } else if (duration == 0) {
                sender.sendMessage(plugin.parseMessage(
                        "<color:#FF4444>❌ ɪɴᴠᴀʟɪᴅ ᴅᴜʀᴀᴛɪᴏɴ!</color> <gray>ᴇxᴀᴍᴘʟᴇꜱ: 10ᴍ, 1ʜ, 1ᴅ</gray>"));
                return true;
            }
        }

        // Parse reason (optional)
        String reason = "ɴᴏ ʀᴇᴀꜱᴏɴ ꜱᴘᴇᴄɪꜰɪᴇᴅ";
        if (args.length >= 3) {
            StringBuilder reasonBuilder = new StringBuilder();
            for (int i = 2; i < args.length; i++) {
                reasonBuilder.append(args[i]);
                if (i < args.length - 1) {
                    reasonBuilder.append(" ");
                }
            }
            reason = reasonBuilder.toString();
        }

        // Mute the player
        String muterName = sender instanceof Player ? sender.getName() : "Console";
        plugin.getMuteManager().mutePlayer(target, muterName, duration, reason);

        // Send confirmation to sender
        sender.sendMessage(plugin.parseMessage(
                "<gradient:#58FF00:#29FF06>✔ ᴍᴜᴛᴇᴅ</gradient> <yellow>" + target.getName() + "</yellow>"));
        sender.sendMessage(plugin.parseMessage(
                "  <gray>»</gray> <white>ᴅᴜʀᴀᴛɪᴏɴ:</white> <yellow>" + durationStr + "</yellow>"));
        sender.sendMessage(plugin.parseMessage(
                "  <gray>»</gray> <white>ʀᴇᴀꜱᴏɴ:</white> <yellow>" + reason + "</yellow>"));

        return true;
    }

    private long parseDuration(String input) {
        if (input == null || input.isEmpty()) {
            return -1;
        }

        try {
            char unit = input.charAt(input.length() - 1);
            long value = Long.parseLong(input.substring(0, input.length() - 1));

            switch (Character.toLowerCase(unit)) {
                case 's': return value * 1000;
                case 'm': return value * 60 * 1000;
                case 'h': return value * 60 * 60 * 1000;
                case 'd': return value * 24 * 60 * 60 * 1000;
                case 'w': return value * 7 * 24 * 60 * 60 * 1000;
                default:
                    // Try parsing as minutes if no unit
                    return Long.parseLong(input) * 60 * 1000;
            }
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String formatDuration(long millis) {
        long seconds = millis / 1000;

        if (seconds < 60) {
            return seconds + " ꜱᴇᴄᴏɴᴅꜱ";
        } else if (seconds < 3600) {
            return (seconds / 60) + " ᴍɪɴᴜᴛᴇꜱ";
        } else if (seconds < 86400) {
            return (seconds / 3600) + " ʜᴏᴜʀꜱ";
        } else if (seconds < 604800) {
            return (seconds / 86400) + " ᴅᴀʏꜱ";
        } else {
            return (seconds / 604800) + " ᴡᴇᴇᴋꜱ";
        }
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(plugin.parseMessage("<b><gradient:#FFD700:#FFA500>═══ ᴍᴜᴛᴇ ᴄᴏᴍᴍᴀɴᴅ ═══</gradient></b>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴍᴜᴛᴇ <ᴘʟᴀʏᴇʀ></yellow> <gray>— ᴘᴇʀᴍᴀɴᴇɴᴛ ᴍᴜᴛᴇ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴍᴜᴛᴇ <ᴘʟᴀʏᴇʀ> <ᴛɪᴍᴇ></yellow> <gray>— ᴛɪᴍᴇᴅ ᴍᴜᴛᴇ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴍᴜᴛᴇ <ᴘʟᴀʏᴇʀ> <ᴛɪᴍᴇ> <ʀᴇᴀꜱᴏɴ></yellow>"));
        sender.sendMessage(plugin.parseMessage("  <gray>ᴛɪᴍᴇ: 10ꜱ, 5ᴍ, 1ʜ, 1ᴅ, 1ᴡ</gray>"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            return filterCompletions(Arrays.asList("10m", "30m", "1h", "6h", "12h", "1d", "7d"), args[1]);
        }

        return new ArrayList<>();
    }

    private List<String> filterCompletions(List<String> options, String input) {
        return options.stream()
                .filter(s -> s.toLowerCase().startsWith(input.toLowerCase()))
                .collect(Collectors.toList());
    }
}