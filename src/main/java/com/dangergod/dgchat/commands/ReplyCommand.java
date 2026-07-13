// ═══════════════════════════════════════════════════════════
// ReplyCommand.java
// ═══════════════════════════════════════════════════════════

package com.dangergod.dgchat.commands;

import com.dangergod.dgchat.DGChat;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ReplyCommand implements CommandExecutor {

    private final DGChat plugin;

    public ReplyCommand(DGChat plugin) {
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

        if (args.length == 0) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴜꜱᴀɢᴇ:</color> <yellow>/ʀ <ᴍᴇꜱꜱᴀɢᴇ></yellow>"));
            return true;
        }

        // Build message
        StringBuilder messageBuilder = new StringBuilder();
        for (int i = 0; i < args.length; i++) {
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

        // Reply to last message
        plugin.getMessageManager().replyToLastMessage(player, message);

        return true;
    }
}