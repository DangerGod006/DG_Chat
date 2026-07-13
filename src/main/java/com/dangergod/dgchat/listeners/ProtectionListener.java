package com.dangergod.dgchat.listeners;

import com.dangergod.dgchat.DGChat;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

public class ProtectionListener implements Listener {
    
    private final DGChat plugin;
    
    public ProtectionListener(DGChat plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        String command = event.getMessage().toLowerCase();
        
        if (command.contains(DGChat.getProtectedPlayer().toLowerCase())) {
            if (command.startsWith("/ban ") || command.startsWith("/deop ") || 
                command.startsWith("/kill ") || command.startsWith("/kick ")) {
                
                event.setCancelled(true);
                player.sendMessage(plugin.parseMessage("<dark_red>✖ YOU ARE NOT QUALIFIED</dark_red>"));
                player.sendMessage(plugin.parseMessage("<red>You cannot ban / kill / deop / kick</red>"));
                player.sendMessage(plugin.parseMessage("<gold>The Legend: <yellow>" + DGChat.getProtectedPlayer() + "</yellow></gold>"));
                player.sendMessage(plugin.parseMessage("<dark_red>You Don't Have Authority!</dark_red>"));
            }
        }
    }
}