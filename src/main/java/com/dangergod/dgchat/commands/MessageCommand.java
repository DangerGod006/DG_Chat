// ═══════════════════════════════════════════════════════════
// MessageCommand.java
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
import java.util.List;
import java.util.stream.Collectors;

public class MessageCommand implements CommandExecutor, TabCompleter {

    private final DGChat plugin;

    public MessageCommand(DGChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴏɴʟʏ ᴘʟᴀʏᴇʀꜱ ᴄᴀɴ ᴜꜱᴇ ᴛʜɪꜱ ᴄᴏᴍᴍᴀɴᴅ!</color>"));
            return true;
        }

        Player player = (Player) sender;

        if (args.length < 2) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴜꜱᴀɢᴇ:</color> <yellow>/ᴍꜱɢ <ᴘʟᴀʏᴇʀ> <ᴍᴇꜱꜱᴀɢᴇ></yellow>"));
            return true;
        }

        String targetName = args[0];

        // Build message
        StringBuilder messageBuilder = new StringBuilder();
        for (int i = 1; i < args.length; i++) {
            messageBuilder.append(args[i]);
            if (i < args.length - 1) {
                messageBuilder.append(" ");
            }
        }
        String message = messageBuilder.toString();

        // Check for empty message
        if (message.trim().isEmpty()) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴍᴇꜱꜱᴀɢᴇ ᴄᴀɴɴᴏᴛ ʙᴇ ᴇᴍᴘᴛʏ!</color>"));
            return true;
        }

        // Send the message
        plugin.getMessageManager().sendMessage(player, targetName, message);

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .filter(p -> !p.equals(sender))
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}