// ═══════════════════════════════════════════════════════════
// MsgToggleCommand.java
// ═══════════════════════════════════════════════════════════

package com.dangergod.dgchat.commands;

import com.dangergod.dgchat.DGChat;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class MsgToggleCommand implements CommandExecutor, TabCompleter {

    private final DGChat plugin;

    public MsgToggleCommand(DGChat plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>ᴏɴʟʏ ᴘʟᴀʏᴇʀꜱ ᴄᴀɴ ᴜꜱᴇ ᴛʜɪꜱ ᴄᴏᴍᴍᴀɴᴅ!</color>"));
            return true;
        }

        Player player = (Player) sender;

        // Check for admin toggling other players
        if (args.length > 0 && sender.hasPermission("dgchat.admin.msgtoggle")) {
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(plugin.parseMessage(
                        "<color:#FF4444>ᴘʟᴀʏᴇʀ ɴᴏᴛ ꜰᴏᴜɴᴅ!</color>"));
                return true;
            }

            boolean newState = plugin.getMessageManager().toggleMessages(target);
            String status = newState ?
                    "<gradient:#58FF00:#29FF06>ᴇɴᴀʙʟᴇᴅ</gradient>" :
                    "<color:#FF4444>ᴅɪꜱᴀʙʟᴇᴅ</color>";

            sender.sendMessage(plugin.parseMessage(
                    "<gradient:#FFD700:#FFA500>ɪɴꜰᴏ</gradient> <gray>ᴘʀɪᴠᴀᴛᴇ ᴍᴇꜱꜱᴀɢᴇꜱ ꜰᴏʀ <yellow>" + target.getName() + "</yellow>:</gray> " + status));
            return true;
        }

        // Toggle own messages
        boolean newState = plugin.getMessageManager().toggleMessages(player);

        if (newState) {
            player.sendMessage(plugin.parseMessage(
                    "<gradient:#58FF00:#29FF06>✔ ᴘʀɪᴠᴀᴛᴇ ᴍᴇꜱꜱᴀɢᴇꜱ ᴇɴᴀʙʟᴇᴅ!</gradient> <gray>ʏᴏᴜ ᴄᴀɴ ɴᴏᴡ ʀᴇᴄᴇɪᴠᴇ ᴍᴇꜱꜱᴀɢᴇꜱ.</gray>"));
            playSound(player, "BLOCK_NOTE_BLOCK_PLING", 1.0f, 1.2f);
        } else {
            player.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>✖ ᴘʀɪᴠᴀᴛᴇ ᴍᴇꜱꜱᴀɢᴇꜱ ᴅɪꜱᴀʙʟᴇᴅ!</color> <gray>ʏᴏᴜ ᴡɪʟʟ ɴᴏ ʟᴏɴɢᴇʀ ʀᴇᴄᴇɪᴠᴇ ᴍᴇꜱꜱᴀɢᴇꜱ.</gray>"));
            playSound(player, "BLOCK_NOTE_BLOCK_BASS", 1.0f, 0.8f);
        }

        return true;
    }

    private void playSound(Player player, String soundName, float volume, float pitch) {
        try {
            Sound sound = Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException ignored) {}
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("dgchat.admin.msgtoggle")) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}