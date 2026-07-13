package com.dangergod.dgchat.listeners;

import com.dangergod.dgchat.DGChat;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class JoinLeaveListener implements Listener {

    private final DGChat plugin;

    public JoinLeaveListener(DGChat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        plugin.getNameTagManager().onJoin(event.getPlayer());
        plugin.getTabListManager().onJoin(event.getPlayer());
        plugin.getPingSpoofManager().onJoin(event.getPlayer());
        plugin.getBossBarManager().onJoin(event.getPlayer());
        plugin.getBelowNameManager().onJoin(event.getPlayer());
        plugin.getRestartManager().onPlayerJoin(event.getPlayer());

        // Pre-warm hover cache so first chat message has full hover
        Bukkit.getScheduler().runTaskLater(plugin, () ->
                plugin.getHoverManager().buildPlayerHover(event.getPlayer()), 20L);

        if (!plugin.getConfig().getBoolean("join-leave.enabled", true)) {
            return;
        }

        String msg = plugin.getConfig().getString("join-leave.join-message", "");
        if (msg.isEmpty()) {
            return;
        }

        msg = plugin.getPlaceholder(event.getPlayer(), msg)
                .replace("%player_name%", event.getPlayer().getName());
        event.joinMessage(plugin.parseMessage(msg));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getNameTagManager().onQuit(event.getPlayer());
        plugin.getTabListManager().onQuit(event.getPlayer());
        plugin.getBossBarManager().onQuit(event.getPlayer());
        plugin.getBelowNameManager().onQuit(event.getPlayer());
        plugin.getHoverManager().invalidateCache(event.getPlayer());

        if (!plugin.getConfig().getBoolean("join-leave.enabled", true)) {
            return;
        }

        String msg = plugin.getConfig().getString("join-leave.leave-message", "");
        if (msg.isEmpty()) {
            return;
        }

        msg = plugin.getPlaceholder(event.getPlayer(), msg)
                .replace("%player_name%", event.getPlayer().getName());
        event.quitMessage(plugin.parseMessage(msg));
    }
}
