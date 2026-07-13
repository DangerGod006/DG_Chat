package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * TAB-style BossBar manager.
 */
public class BossBarManager {

    private final DGChat plugin;
    private final List<BossBarEntry> entries = new ArrayList<>();
    private final Map<UUID, Set<String>> visibleBars = new ConcurrentHashMap<>();
    private final Set<UUID> toggledOff = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private BukkitTask animationTask;
    private boolean enabled;

    public BossBarManager(DGChat plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        entries.clear();
        ConfigurationSection cfg = plugin.getBossbarConfig();
        if (cfg == null) return;

        this.enabled = cfg.getBoolean("enabled", true);
        if (!enabled) return;

        ConfigurationSection bars = cfg.getConfigurationSection("bars");
        if (bars == null) return;

        for (String key : bars.getKeys(false)) {
            ConfigurationSection bar = bars.getConfigurationSection(key);
            if (bar == null || !bar.getBoolean("enabled", true)) continue;
            entries.add(new BossBarEntry(key, bar));
        }

        for (Player p : Bukkit.getOnlinePlayers()) onJoin(p);
        startAnimationTask();
    }

    public void reload() {
        stopAnimationTask();
        for (Player p : Bukkit.getOnlinePlayers()) removeAll(p);
        visibleBars.clear();
        load();
    }

    public void unload() {
        stopAnimationTask();
        for (Player p : Bukkit.getOnlinePlayers()) removeAll(p);
        visibleBars.clear();
        entries.clear();
    }

    public void onJoin(Player player) {
        if (!enabled) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            if (toggledOff.contains(player.getUniqueId())) return;
            showEligible(player);
        }, 2L);
    }

    public void onQuit(Player player) {
        visibleBars.remove(player.getUniqueId());
    }

    private void showEligible(Player player) {
        for (BossBarEntry entry : entries) {
            if (entry.isConditionMet(player)) show(player, entry);
            else hide(player, entry);
        }
    }

    private void show(Player player, BossBarEntry entry) {
        Set<String> shown = visibleBars.computeIfAbsent(player.getUniqueId(), k -> new HashSet<>());
        if (shown.contains(entry.name)) return;
        shown.add(entry.name);
        player.showBossBar(entry.getBossBar(player));
    }

    private void hide(Player player, BossBarEntry entry) {
        Set<String> shown = visibleBars.get(player.getUniqueId());
        if (shown == null || !shown.contains(entry.name)) return;
        shown.remove(entry.name);
        player.hideBossBar(entry.getBossBar(player));
    }

    private void removeAll(Player player) {
        for (BossBarEntry entry : entries) {
            player.hideBossBar(entry.getBossBar(player));
        }
        visibleBars.remove(player.getUniqueId());
    }

    public void toggle(Player player) {
        if (toggledOff.contains(player.getUniqueId())) {
            toggledOff.remove(player.getUniqueId());
            showEligible(player);
            player.sendMessage(plugin.parseMessage(plugin.getBossbarConfig().getString("toggle-on-message", "<gradient:#58FF00:#29FF06>✔ BossBar enabled!</gradient>")));
        } else {
            toggledOff.add(player.getUniqueId());
            removeAll(player);
            player.sendMessage(plugin.parseMessage(plugin.getBossbarConfig().getString("toggle-off-message", "<gradient:#ED213A:#93291E>✖ BossBar disabled!</gradient>")));
        }
    }

    private void startAnimationTask() {
        stopAnimationTask();
        if (entries.isEmpty()) return;
        int interval = plugin.getBossbarConfig().getInt("refresh-interval", 20);

        animationTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            // Tick all entries once per task run
            for (BossBarEntry entry : entries) {
                entry.tick();
            }

            for (Player player : Bukkit.getOnlinePlayers()) {
                if (toggledOff.contains(player.getUniqueId())) continue;
                for (BossBarEntry entry : entries) {
                    boolean condMet = entry.isConditionMet(player);
                    boolean isShown = visibleBars.getOrDefault(player.getUniqueId(), Collections.emptySet()).contains(entry.name);

                    if (condMet && !isShown) show(player, entry);
                    else if (!condMet && isShown) hide(player, entry);
                    else if (condMet) entry.refresh(player);
                }
            }
        }, interval, interval);
    }

    private void stopAnimationTask() {
        if (animationTask != null) {
            animationTask.cancel();
            animationTask = null;
        }
    }

    private class BossBarEntry {
        final String name;
        final String condition;
        final List<String> titleFrames;
        final String progressExpression;
        final BossBar.Color color;
        final BossBar.Overlay overlay;
        final Map<UUID, BossBar> playerBars = new ConcurrentHashMap<>();
        int frameIndex = 0;

        BossBarEntry(String name, ConfigurationSection cfg) {
            this.name = name;
            this.condition = cfg.getString("display-condition", "");
            String titleRaw = cfg.getString("title", name);
            this.titleFrames = Arrays.asList(titleRaw.split("<f>"));
            this.progressExpression = cfg.getString("progress", "100");
            this.color = parseColor(cfg.getString("color", "PURPLE"));
            this.overlay = parseOverlay(cfg.getString("style", "PROGRESS"));
        }

        void tick() {
            frameIndex = (frameIndex + 1) % titleFrames.size();
        }

        BossBar getBossBar(Player player) {
            return playerBars.computeIfAbsent(player.getUniqueId(), k -> BossBar.bossBar(resolveTitle(player), resolveProgress(player), color, overlay));
        }

        void refresh(Player player) {
            BossBar bar = playerBars.get(player.getUniqueId());
            if (bar == null) return;
            bar.name(resolveTitle(player));
            bar.progress(resolveProgress(player));
        }

        boolean isConditionMet(Player player) {
            if (condition.isEmpty()) return true;
            return evalCondition(player, condition);
        }

        Component resolveTitle(Player player) {
            String frame = titleFrames.get(frameIndex % titleFrames.size());
            return plugin.parseMessage(resolve(player, frame));
        }

        float resolveProgress(Player player) {
            String raw = resolve(player, progressExpression);
            try {
                float v = Float.parseFloat(raw.trim());
                return Math.max(0f, Math.min(1f, v / 100f));
            } catch (Exception e) { return 1f; }
        }

        private BossBar.Color parseColor(String s) {
            try { return BossBar.Color.valueOf(s.toUpperCase()); }
            catch (Exception e) { return BossBar.Color.PURPLE; }
        }

        private BossBar.Overlay parseOverlay(String s) {
            try { return BossBar.Overlay.valueOf(s.toUpperCase()); }
            catch (Exception e) { return BossBar.Overlay.PROGRESS; }
        }
    }

    private String resolve(Player player, String input) {
        if (input == null || input.isEmpty()) return "";
        if (input.contains("%animation:")) input = plugin.getAnimationManager().resolve(input, player);
        input = input.replace("%player_name%", player.getName())
                     .replace("%ping%", String.valueOf(player.getPing()))
                     .replace("%world%", player.getWorld().getName())
                     .replace("%online%", String.valueOf(Bukkit.getOnlinePlayers().size()))
                     .replace("%health%", String.valueOf((int) player.getHealth()))
                     .replace("%level%", String.valueOf(player.getLevel()));
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            input = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, input);
        }
        return input;
    }

    private boolean evalCondition(Player player, String condition) {
        if (condition.startsWith("permission:")) return player.hasPermission(condition.substring(11).trim());
        if (condition.contains("!=")) {
            String[] parts = condition.split("!=", 2);
            return !resolve(player, parts[0].trim()).equalsIgnoreCase(parts[1].trim());
        }
        if (condition.contains("=")) {
            String[] parts = condition.split("=", 2);
            return resolve(player, parts[0].trim()).equalsIgnoreCase(parts[1].trim());
        }
        return false;
    }
}
