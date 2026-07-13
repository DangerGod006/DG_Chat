package com.dangergod.dgchat.glow;

import com.dangergod.dgchat.DGChat;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class GlowEventListener implements Listener {

    private final DGChat plugin;

    public GlowEventListener(DGChat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent e) {
        GlowEventManager gm = plugin.getGlowEventManager();
        if (gm == null || !GlowEventManager.isRunning) return;
        Player dead = e.getEntity();
        if (!gm.isGlowPlayer(dead.getUniqueId())) return;
        Player killer = dead.getKiller();
        gm.onGlowPlayerDied(dead, killer);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        GlowEventManager gm = plugin.getGlowEventManager();
        if (gm == null || !GlowEventManager.isRunning) return;
        gm.handleDisconnect(e.getPlayer());
    }
}
