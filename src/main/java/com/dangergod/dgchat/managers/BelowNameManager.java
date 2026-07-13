package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;
import org.jetbrains.annotations.NotNull;

public class BelowNameManager {

    private static final String OBJECTIVE_NAME = "DGChat-BN";

    private final DGChat plugin;
    private boolean enabled;

    public BelowNameManager(DGChat plugin) {
        this.plugin = plugin;
        load();
        startUpdateTask();
    }

    // ═══════════════════════════════════════════════════════════
    // LIFECYCLE
    // ═══════════════════════════════════════════════════════════

    public void load() {
        this.enabled = plugin.getConfig().getBoolean("belowname.enabled", false);
        if (!enabled) {
            return;
        }
        registerObjective();
        for (Player p : Bukkit.getOnlinePlayers()) {
            ensureOnScoreboard(p);
            setScore(p);
        }
    }

    public void reload() {
        unregisterObjective();
        load();
    }

    public void unload() {
        unregisterObjective();
    }

    // ═══════════════════════════════════════════════════════════
    // JOIN / QUIT
    // ═══════════════════════════════════════════════════════════

    public void onJoin(Player player) {
        if (!enabled) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            ensureOnScoreboard(player);
            setScore(player);
        }, 2L);
    }

    // ═══════════════════════════════════════════════════════════
    // UPDATE TASK
    // ═══════════════════════════════════════════════════════════

    private void startUpdateTask() {
        // Refresh all players' health every 20 ticks (1s) to keep it accurate
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!enabled) {
                return;
            }
            updateAll();
        }, 20L, 20L);
    }

    // ═══════════════════════════════════════════════════════════
    // OBJECTIVE
    // ═══════════════════════════════════════════════════════════

    private void registerObjective() {
        Scoreboard sb = getSharedScoreboard();
        if (sb == null) {
            return;
        }
        if (sb.getObjective(OBJECTIVE_NAME) != null) {
            return;
        }

        String titleRaw = plugin.getConfig().getString("belowname.title", "&c❤ Health");
        
        Objective obj = sb.registerNewObjective(
                OBJECTIVE_NAME,
                Criteria.DUMMY, // Use DUMMY to allow manual score setting
                plugin.parseMessage(toMiniMessage(titleRaw)),
                RenderType.INTEGER
        );
        obj.setDisplaySlot(DisplaySlot.BELOW_NAME);
    }

    private void unregisterObjective() {
        Scoreboard sb = getSharedScoreboard();
        if (sb == null) {
            return;
        }
        Objective obj = sb.getObjective(OBJECTIVE_NAME);
        if (obj != null) {
            try { obj.unregister(); } catch (Exception ignored) {}
        }
    }

    // ═══════════════════════════════════════════════════════════
    // SCORE UPDATES
    // ═══════════════════════════════════════════════════════════

    public void updateAll() {
        if (!enabled) {
            return;
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            setScore(p);
        }
    }

    private void setScore(Player target) {
        Scoreboard sb = getSharedScoreboard();
        if (sb == null) {
            return;
        }
        Objective obj = sb.getObjective(OBJECTIVE_NAME);
        if (obj == null) {
            return;
        }

        // Force set the score to the current health integer
        int health = (int) Math.ceil(target.getHealth());
        obj.getScore(target.getName()).setScore(health);
    }

    // ═══════════════════════════════════════════════════════════
    // HELPERS
    // ═══════════════════════════════════════════════════════════

    private void ensureOnScoreboard(Player player) {
        Scoreboard sb = getSharedScoreboard();
        if (sb != null && player.getScoreboard() != sb) {
            player.setScoreboard(sb);
        }
    }

    private Scoreboard getSharedScoreboard() {
        if (plugin.getNameTagManager() == null) {
            return null;
        }
        return plugin.getNameTagManager().getScoreboard();
    }

    private String toMiniMessage(String input) {
        if (input == null) {
            return "";
        }
        input = input.replaceAll("&#([0-9A-Fa-f]{6})", "<#$1>");
        return input
                .replace("&0","<black>").replace("&1","<dark_blue>").replace("&2","<dark_green>")
                .replace("&3","<dark_aqua>").replace("&4","<dark_red>").replace("&5","<dark_purple>")
                .replace("&6","<gold>").replace("&7","<gray>").replace("&8","<dark_gray>")
                .replace("&9","<blue>").replace("&a","<green>").replace("&b","<aqua>")
                .replace("&c","<red>").replace("&d","<light_purple>").replace("&e","<yellow>")
                .replace("&f","<white>").replace("&l","<bold>").replace("&r","<reset>");
    }

    public boolean isEnabled() { return enabled; }

    public void onQuit(@NotNull Player player) {
    }
}
