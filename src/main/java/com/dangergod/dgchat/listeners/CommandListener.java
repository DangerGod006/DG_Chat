// ═══════════════════════════════════════════════════════════
// CommandListener.java
// ═══════════════════════════════════════════════════════════

package com.dangergod.dgchat.listeners;

import com.dangergod.dgchat.DGChat;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class CommandListener implements Listener {

    private final DGChat plugin;

    // Commands blocked for muted players
    private final Set<String> mutedBlockedCommands = new HashSet<>(Arrays.asList(
            "/msg", "/message", "/pm", "/tell", "/whisper", "/w", "/m",
            "/r", "/reply",
            "/me", "/say",
            "/shout", "/yell",
            "/helpop", "/ac", "/staffchat"
    ));

    // Commands blocked for all players (unless bypassed)
    private final Set<String> hiddenCommands = new HashSet<>(Arrays.asList(
            "/ver", "/version", "/versions",
            "/pl", "/plugins",
            "/bukkit:plugins", "/bukkit:version",
            "/?", "/bukkit:help",
            "/about", "/icanhasbukkit"
    ));

    public CommandListener(DGChat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        String fullCommand = event.getMessage().toLowerCase();
        String command = fullCommand.split(" ")[0];

        // Block commands for muted players
        if (plugin.getMuteManager().isMuted(player)) {
            if (isBlockedForMuted(command)) {
                event.setCancelled(true);
                player.sendMessage(plugin.parseMessage(
                        "<gradient:#ED213A:#93291E>🔇 You are muted!</gradient> <gray>You cannot use this command.</gray>"));
                return;
            }
        }

        // Block hidden commands
        if (!player.hasPermission("dgchat.bypass.commands")) {
            if (isHiddenCommand(command)) {
                event.setCancelled(true);
                player.sendMessage(plugin.parseMessage(
                        "<gradient:#ED213A:#93291E>❌ Unknown command.</gradient> <gray>Type \"/help\" for help.</gray>"));
                return;
            }
        }

        // Block tab-completion abuse (extremely long commands)
        if (fullCommand.length() > 256) {
            event.setCancelled(true);
            player.sendMessage(plugin.parseMessage(
                    "<gradient:#ED213A:#93291E>❌ Command too long!</gradient>"));
            return;
        }
    }

    private boolean isBlockedForMuted(String command) {
        return mutedBlockedCommands.contains(command);
    }

    private boolean isHiddenCommand(String command) {
        return hiddenCommands.contains(command);
    }
}