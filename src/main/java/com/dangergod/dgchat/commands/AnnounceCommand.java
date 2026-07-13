package com.dangergod.dgchat.commands;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;

public class AnnounceCommand implements CommandExecutor {
    
    private final DGChat plugin;
    
    public AnnounceCommand(DGChat plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("dgchat.announce")) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>ʏᴏᴜ ᴅᴏɴ'ᴛ ʜᴀᴠᴇ ᴘᴇʀᴍɪꜱꜱɪᴏɴ!</color>"));
            return true;
        }
        
        if (args.length == 0) {
            sender.sendMessage(plugin.parseMessage("<color:#FF4444>ᴜꜱᴀɢᴇ: /ᴀɴɴᴏᴜɴᴄᴇ <ᴍᴇꜱꜱᴀɢᴇ></color>"));
            return true;
        }
        
        StringBuilder messageBuilder = new StringBuilder();
        for (int i = 0; i < args.length; i++) {
            messageBuilder.append(args[i]);
            if (i < args.length - 1) {
                messageBuilder.append(" ");
            }
        }
        
        String message = messageBuilder.toString();
        
        // Get configured messages
        String titleMsg = plugin.getConfig().getString("announce.title", 
            "<gradient:#FFD700:#FFA500>Announcement</gradient>");
        String subtitleMsg = plugin.getConfig().getString("announce.subtitle", 
            "<gradient:#87CEEB:#B0E0E6>Read Chat For Details</gradient>");
        String chatFormat = plugin.getConfig().getString("announce.chat-format", 
            "<gradient:#FF6B35:#F7931E>📢 %message%</gradient>");
        
        // Replace message placeholder
        chatFormat = chatFormat.replace("%message%", message);
        
        // Parse components
        Component title = plugin.parseMessage(titleMsg);
        Component subtitle = plugin.parseMessage(subtitleMsg);
        Component chat = plugin.parseMessage(chatFormat);
        
        // Get timing configuration
        int fadeIn = plugin.getConfig().getInt("announce.title-fade-in", 10);
        int stay = plugin.getConfig().getInt("announce.title-stay", 60);
        int fadeOut = plugin.getConfig().getInt("announce.title-fade-out", 20);
        
        // Get sound configuration
        boolean soundEnabled = plugin.getConfig().getBoolean("announce.sound-enabled", true);
        String soundName = plugin.getConfig().getString("sounds.announcement", "ENTITY_PLAYER_LEVELUP");
        Sound sound;
        try {
            sound = Sound.valueOf(soundName);
        } catch (IllegalArgumentException e) {
            sound = Sound.ENTITY_PLAYER_LEVELUP;
        }
        
        // Broadcast to all players
        for (Player player : Bukkit.getOnlinePlayers()) {
            // Send title
            player.showTitle(Title.title(
                title,
                subtitle,
                Title.Times.times(
                    Duration.ofMillis(fadeIn * 50L), // Convert ticks to milliseconds
                    Duration.ofMillis(stay * 50L),
                    Duration.ofMillis(fadeOut * 50L)
                )
            ));
            
            // Send chat message
            player.sendMessage(chat);
            
            // Play sound
            if (soundEnabled) {
                player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
            }
        }
        
        // Confirm to sender
        sender.sendMessage(plugin.parseMessage(
            "<gradient:#58FF00:#29FF06>✔ ᴀɴɴᴏᴜɴᴄᴇᴍᴇɴᴛ ꜱᴇɴᴛ ᴛᴏ ᴀʟʟ ᴘʟᴀʏᴇʀꜱ!</gradient>"));
        
        // Log to console
        plugin.getLogger().info("Announcement by " + sender.getName() + ": " + message);
        
        return true;
    }
}