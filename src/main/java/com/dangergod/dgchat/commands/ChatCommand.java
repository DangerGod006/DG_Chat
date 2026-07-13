// ═══════════════════════════════════════════════════════════
// ChatCommand.java
// ═══════════════════════════════════════════════════════════

package com.dangergod.dgchat.commands;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class ChatCommand implements CommandExecutor, TabCompleter {

    private final DGChat plugin;

    public ChatCommand(DGChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("dgchat.admin.chat")) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ɴᴏ ᴘᴇʀᴍɪꜱꜱɪᴏɴ!</color> <gray>ʏᴏᴜ ɴᴇᴇᴅ <red>dgchat.admin.chat</red></gray>"));
            return true;
        }

        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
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

            case "status":
                sendStatus(sender);
                break;

            case "clear":
            case "cc":
                handleClearChat(sender);
                break;

            case "slow":
            case "slowmode":
                handleSlowMode(sender, args);
                break;

            default:
                sendUsage(sender);
                break;
        }

        return true;
    }

    private void handleClearChat(CommandSender sender) {
        if (!sender.hasPermission("dgchat.admin.clearchat")) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ɴᴏ ᴘᴇʀᴍɪꜱꜱɪᴏɴ!</color>"));
            return;
        }

        if (sender instanceof Player) {
            plugin.getChatManager().clearChat((Player) sender);
        } else {
            // Console clear
            plugin.getChatManager().clearChat(null);
            sender.sendMessage(plugin.parseMessage(
                    "<gradient:#58FF00:#29FF06>✔ ᴄʜᴀᴛ ᴄʟᴇᴀʀᴇᴅ ꜱᴜᴄᴄᴇꜱꜱꜰᴜʟʟʏ!</gradient>"));
        }
    }

    private void handleSlowMode(CommandSender sender, String[] args) {
        if (!sender.hasPermission("dgchat.admin.slowmode")) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ɴᴏ ᴘᴇʀᴍɪꜱꜱɪᴏɴ!</color>"));
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴜꜱᴀɢᴇ:</color> <yellow>/ᴄʜᴀᴛ ꜱʟᴏᴡ <ᴏꜰꜰ|ꜱᴇᴄᴏɴᴅꜱ></yellow>"));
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
                        "<color:#FF4444>❌ ɪɴᴠᴀʟɪᴅ!</color> <gray>ᴍᴜꜱᴛ ʙᴇ 1-300 ꜱᴇᴄᴏɴᴅꜱ.</gray>"));
                return;
            }
            plugin.getChatManager().setSlowMode(true, seconds);
        } catch (NumberFormatException e) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ɪɴᴠᴀʟɪᴅ ɴᴜᴍʙᴇʀ!</color>"));
        }
    }

    private void sendStatus(CommandSender sender) {
        boolean chatEnabled = plugin.getChatManager().isGlobalChatEnabled();
        boolean slowMode = plugin.getChatManager().isSlowModeEnabled();
        int slowDelay = plugin.getChatManager().getSlowModeDelay();

        String chatStatus = chatEnabled ?
                "<gradient:#58FF00:#29FF06>ᴇɴᴀʙʟᴇᴅ</gradient>" :
                "<color:#FF4444>ᴅɪꜱᴀʙʟᴇᴅ</color>";
        String slowStatus = slowMode ?
                "<gradient:#FFD700:#FFA500>" + slowDelay + "ꜱ</gradient>" :
                "<gray>ᴏꜰꜰ</gray>";

        sender.sendMessage(Component.empty());
        sender.sendMessage(plugin.parseMessage("<gradient:#FFD700:#FFA500><bold>═══ ᴄʜᴀᴛ ꜱᴛᴀᴛᴜꜱ ═══</bold></gradient>"));
        sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>ɢʟᴏʙᴀʟ ᴄʜᴀᴛ:</white> " + chatStatus));
        sender.sendMessage(plugin.parseMessage("  <gray>»</gray> <white>ꜱʟᴏᴡ ᴍᴏᴅᴇ:</white> " + slowStatus));
        sender.sendMessage(Component.empty());
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(Component.empty());
        sender.sendMessage(plugin.parseMessage("<gradient:#FFD700:#FFA500><bold>═══ ᴄʜᴀᴛ ᴄᴏᴍᴍᴀɴᴅꜱ ═══</bold></gradient>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴄʜᴀᴛ ᴏɴ</yellow> <gray>— ᴇɴᴀʙʟᴇ ɢʟᴏʙᴀʟ ᴄʜᴀᴛ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴄʜᴀᴛ ᴏꜰꜰ</yellow> <gray>— ᴅɪꜱᴀʙʟᴇ ɢʟᴏʙᴀʟ ᴄʜᴀᴛ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴄʜᴀᴛ ᴛᴏɢɢʟᴇ</yellow> <gray>— ᴛᴏɢɢʟᴇ ᴄʜᴀᴛ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴄʜᴀᴛ ꜱᴛᴀᴛᴜꜱ</yellow> <gray>— ᴠɪᴇᴡ ᴄʜᴀᴛ ꜱᴛᴀᴛᴜꜱ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴄʜᴀᴛ ᴄʟᴇᴀʀ</yellow> <gray>— ᴄʟᴇᴀʀ ᴄʜᴀᴛ</gray>"));
        sender.sendMessage(plugin.parseMessage("  <yellow>/ᴄʜᴀᴛ ꜱʟᴏᴡ <ꜱᴇᴄ></yellow> <gray>— ꜱᴇᴛ ꜱʟᴏᴡ ᴍᴏᴅᴇ</gray>"));
        sender.sendMessage(Component.empty());
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = Arrays.asList("on", "off", "toggle", "status", "clear", "slow");
            return filterCompletions(options, args[0]);
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("slow") || args[0].equalsIgnoreCase("slowmode"))) {
            return filterCompletions(Arrays.asList("off", "3", "5", "10", "30", "60"), args[1]);
        }

        return new ArrayList<>();
    }

    private List<String> filterCompletions(List<String> options, String input) {
        return options.stream()
                .filter(s -> s.toLowerCase().startsWith(input.toLowerCase()))
                .collect(Collectors.toList());
    }
}