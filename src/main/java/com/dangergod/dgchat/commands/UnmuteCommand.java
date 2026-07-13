// ═══════════════════════════════════════════════════════════
// UnmuteCommand.java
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

public class UnmuteCommand implements CommandExecutor, TabCompleter {

    private final DGChat plugin;

    public UnmuteCommand(DGChat plugin) {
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
            sender.sendMessage(plugin.parseMessage(
                    "<color:#FF4444>❌ ᴜꜱᴀɢᴇ:</color> <yellow>/ᴜɴᴍᴜᴛᴇ <ᴘʟᴀʏᴇʀ></yellow>"));
            return true;
        }

        String targetName = args[0];

        // Check if player is muted
        if (!plugin.getMuteManager().isMutedByName(targetName)) {
            sender.sendMessage(plugin.parseMessage(
                    "<gradient:#FFD700:#FFA500>⚠ " + targetName + " ɪꜱ ɴᴏᴛ ᴍᴜᴛᴇᴅ!</gradient>"));
            return true;
        }

        // Unmute the player
        if (sender instanceof Player) {
            Player target = Bukkit.getPlayerExact(targetName);
            if (target != null) {
                plugin.getMuteManager().unmutePlayer(target, (Player) sender);
            } else {
                plugin.getMuteManager().unmutePlayer(targetName, (Player) sender);
            }
        } else {
            plugin.getMuteManager().unmutePlayer(targetName, null);
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            // Show muted players
            List<String> mutedPlayers = plugin.getMuteManager().getMutedPlayerNames();
            return mutedPlayers.stream()
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}